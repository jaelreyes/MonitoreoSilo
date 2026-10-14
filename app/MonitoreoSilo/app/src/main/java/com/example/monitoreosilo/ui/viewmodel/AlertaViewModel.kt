package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class FiltroAlertas(val etiqueta: String) {
    TODAS("Todas"), PENDIENTES("Pendientes"), LEIDAS("Leídas")
}

data class AlertaDetalleUi(
    val alerta: Alerta,
    val idGranja: Long,
    val nombreGranja: String,
    val codigoSilo: String
)

class AlertaViewModel(
    private val alertaRepository: AlertaRepository,
    private val siloRepository: SiloRepository,
    private val granjaRepository: GranjaRepository
) : ViewModel() {
    val granjas = granjaRepository.obtenerGranjas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _idGranja = MutableStateFlow<Long?>(null)
    private val _filtro = MutableStateFlow(FiltroAlertas.TODAS)
    val filtro = _filtro.asStateFlow()
    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _marcando = MutableStateFlow<Set<Long>>(emptySet())
    val marcando = _marcando.asStateFlow()
    private var cargaJob: Job? = null
    private var numeroCarga = 0
    private var nombresSincronizados = false

    @OptIn(ExperimentalCoroutinesApi::class)
    val detalles: StateFlow<List<AlertaDetalleUi>> = _idGranja
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList<AlertaDetalleUi>())
            else combine(
                alertaRepository.obtenerAlertasPorGranja(id),
                siloRepository.obtenerSilosPorGranja(id),
                granjaRepository.obtenerGranjas(),
                _filtro
            ) { lista, silos, granjas, filtro ->
                val nombre = granjas.firstOrNull { it.id == id }?.nombre
                    ?.takeIf { it.isNotBlank() } ?: "Granja #$id"
                val silosPorId = silos.associateBy { it.id }
                lista.filter {
                    when (filtro) {
                        FiltroAlertas.TODAS -> true
                        FiltroAlertas.PENDIENTES -> !it.leida
                        FiltroAlertas.LEIDAS -> it.leida
                    }
                }.sortedWith(compareByDescending<Alerta> { it.fecha }.thenByDescending { it.id })
                    .map { alerta ->
                        AlertaDetalleUi(
                            alerta = alerta,
                            idGranja = id,
                            nombreGranja = nombre,
                            codigoSilo = silosPorId[alerta.idSilo]?.codigo
                                ?.takeIf { it.isNotBlank() } ?: "Silo #${alerta.idSilo}"
                        )
                    }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Conserva la propiedad anterior para otros consumidores.
    val alertas: StateFlow<List<Alerta>> = detalles.map { lista -> lista.map { it.alerta } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun cargarAlertas(idGranja: Long) {
        if (idGranja <= 0L || (_idGranja.value == idGranja && _cargando.value)) return
        val cargaActual = ++numeroCarga
        cargaJob?.cancel()
        _idGranja.value = idGranja
        _cargando.value = true
        _error.value = null
        cargaJob = viewModelScope.launch {
            try {
                val avisos = mutableListOf<String>()
                // Evita descargar el catálogo de granjas cada 30 segundos.
                // Si falla, vuelve a intentarlo en la siguiente actualización.
                if (!nombresSincronizados) {
                    val resultado = granjaRepository.sincronizarGranjas()
                    nombresSincronizados = resultado.isSuccess
                    if (resultado.isFailure) avisos.add(
                        resultado.exceptionOrNull()?.message ?: "No se pudieron actualizar los nombres de las granjas."
                    )
                }
                val resultadoSilos = siloRepository.sincronizarSilosPorGranja(idGranja)
                if (resultadoSilos.isFailure) avisos.add(
                    resultadoSilos.exceptionOrNull()?.message ?: "No se pudieron actualizar los silos."
                )
                val resultadoAlertas = alertaRepository.sincronizarAlertas()
                if (resultadoAlertas.isFailure) avisos.add(
                    resultadoAlertas.exceptionOrNull()?.message ?: "No se pudieron actualizar las alertas."
                )
                if (numeroCarga == cargaActual) _error.value =
                    avisos.takeIf { it.isNotEmpty() }?.joinToString("\n")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (numeroCarga == cargaActual) _error.value =
                    "No se pudo completar la actualización de las alertas."
            } finally {
                if (numeroCarga == cargaActual) _cargando.value = false
            }
        }
    }

    fun cambiarFiltro(filtro: FiltroAlertas) { _filtro.value = filtro }

    fun marcarLeida(idAlerta: Long) {
        if (idAlerta in _marcando.value) return
        val granjaActual = _idGranja.value
        _marcando.value = _marcando.value + idAlerta
        _error.value = null
        viewModelScope.launch {
            try {
                val resultado = alertaRepository.marcarLeida(idAlerta)
                if (resultado.isFailure && _idGranja.value == granjaActual) {
                    _error.value = resultado.exceptionOrNull()?.message
                        ?: "No se pudo marcar la alerta como leída."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_idGranja.value == granjaActual)
                    _error.value = "No se pudo marcar la alerta como leída."
            } finally {
                _marcando.value = _marcando.value - idAlerta
            }
        }
    }

    fun limpiarError() { _error.value = null }
}

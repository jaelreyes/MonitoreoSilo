package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class FiltroAlertas(val etiqueta: String) {
    TODAS("Todas"),
    PENDIENTES("Pendientes"),
    LEIDAS("Leídas")
}

class AlertaViewModel(
    private val alertaRepository: AlertaRepository,
    private val siloRepository: SiloRepository
) : ViewModel() {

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

    @OptIn(ExperimentalCoroutinesApi::class)
    val alertas: StateFlow<List<Alerta>> = _idGranja
        .flatMapLatest { idGranja ->
            if (idGranja != null) {
                alertaRepository.obtenerAlertasPorGranja(idGranja)
            } else {
                flowOf(emptyList<Alerta>())
            }
        }
        .combine(_filtro) { lista, filtro ->
            val filtradas = when (filtro) {
                FiltroAlertas.TODAS -> lista
                FiltroAlertas.PENDIENTES -> lista.filter { !it.leida }
                FiltroAlertas.LEIDAS -> lista.filter { it.leida }
            }

            filtradas.sortedWith(
                compareByDescending<Alerta> { it.fecha }
                    .thenByDescending { it.id }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cargarAlertas(idGranja: Long) {
        if (idGranja <= 0L) return

        if (_idGranja.value == idGranja && _cargando.value) {
            return
        }

        numeroCarga++
        val cargaActual = numeroCarga

        cargaJob?.cancel()
        _idGranja.value = idGranja
        _cargando.value = true
        _error.value = null

        cargaJob = viewModelScope.launch {
            try {
                val avisos = mutableListOf<String>()

                val resultadoSilos =
                    siloRepository.sincronizarSilosPorGranja(idGranja)

                if (resultadoSilos.isFailure) {
                    avisos.add(
                        resultadoSilos.exceptionOrNull()?.message
                            ?: "No se pudieron actualizar los silos."
                    )
                }

                val resultadoAlertas =
                    alertaRepository.sincronizarAlertas()

                if (resultadoAlertas.isFailure) {
                    avisos.add(
                        resultadoAlertas.exceptionOrNull()?.message
                            ?: "No se pudieron actualizar las alertas."
                    )
                }

                if (numeroCarga == cargaActual) {
                    _error.value = avisos
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString("\n")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (numeroCarga == cargaActual) {
                    _error.value =
                        "No se pudo completar la actualización de las alertas."
                }
            } finally {
                if (numeroCarga == cargaActual) {
                    _cargando.value = false
                }
            }
        }
    }

    fun cambiarFiltro(filtro: FiltroAlertas) {
        _filtro.value = filtro
    }

    fun marcarLeida(idAlerta: Long) {
        if (idAlerta in _marcando.value) return

        _marcando.value = _marcando.value + idAlerta
        _error.value = null

        viewModelScope.launch {
            try {
                val resultado = alertaRepository.marcarLeida(idAlerta)

                if (resultado.isFailure) {
                    _error.value = resultado.exceptionOrNull()?.message
                        ?: "No se pudo marcar la alerta como leída."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo marcar la alerta como leída."
            } finally {
                _marcando.value = _marcando.value - idAlerta
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
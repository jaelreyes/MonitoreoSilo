package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.repository.GranjaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.example.monitoreosilo.model.EstimacionConsumo
import com.example.monitoreosilo.model.estimarConsumo
import java.time.LocalDate
import java.time.LocalDateTime

data class FiltroFechasHistorial(val desde: LocalDate? = null, val hasta: LocalDate? = null)
enum class FiltroTipoHistorial(val etiqueta: String, val tipo: TipoMovimiento?) {
    TODOS("Todos", null), CARGAS("Cargas", TipoMovimiento.CARGA),
    DESCARGAS("Descargas", TipoMovimiento.DESCARGA), CONSUMOS("Consumos", TipoMovimiento.CONSUMO)
}

class SiloDetailViewModel(
    private val siloRepository: SiloRepository,
    private val movimientoRepository: MovimientoRepository,
    private val granjaRepository: GranjaRepository
) : ViewModel() {
    private val _idSiloActual = MutableStateFlow<Long?>(null)
    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _ultimaSincronizacion = MutableStateFlow<LocalDateTime?>(null)
    val ultimaSincronizacion = _ultimaSincronizacion.asStateFlow()
    private val _filtroFechas = MutableStateFlow(FiltroFechasHistorial())
    val filtroFechas = _filtroFechas.asStateFlow()
    private val _filtroTipo = MutableStateFlow(FiltroTipoHistorial.TODOS)
    val filtroTipo = _filtroTipo.asStateFlow()
    private val _errorFiltro = MutableStateFlow<String?>(null)
    val errorFiltro = _errorFiltro.asStateFlow()
    private var cargaJob: Job? = null
    private var numeroCarga = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    val silo: StateFlow<Silo?> = _idSiloActual.flatMapLatest { id ->
        if (id != null) siloRepository.obtenerSiloPorId(id) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val nombreGranja = combine(silo, granjaRepository.obtenerGranjas()) { datos, granjas ->
        datos?.let { s -> granjas.firstOrNull { it.id == s.idGranja }?.nombre ?: "Granja #${s.idGranja}" } ?: ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    @OptIn(ExperimentalCoroutinesApi::class)
    val movimientosSinFiltrar: StateFlow<List<Movimiento>> = _idSiloActual.flatMapLatest { id ->
        if (id != null) movimientoRepository.obtenerMovimientosPorSilo(id)
        else flowOf(emptyList<Movimiento>())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historial: StateFlow<List<Movimiento>> = movimientosSinFiltrar.combine(_filtroFechas) { movimientos, filtro ->
        movimientos.filter { movimiento ->
            val dia = movimiento.fecha.toLocalDate()
            (filtro.desde?.let { !dia.isBefore(it) } ?: true) &&
                (filtro.hasta?.let { !dia.isAfter(it) } ?: true)
        }
    }.combine(_filtroTipo) { movimientos, filtro ->
        movimientos.filter { filtro.tipo == null || it.tipoMovimiento == filtro.tipo }
            .sortedWith(compareByDescending<Movimiento> { it.fecha }.thenByDescending { it.id })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val estimacion: StateFlow<EstimacionConsumo> = _idSiloActual.flatMapLatest { id ->
        if (id == null) flowOf(EstimacionConsumo()) else combine(
            siloRepository.obtenerSiloPorId(id), movimientoRepository.obtenerMovimientosPorSilo(id), _ultimaSincronizacion
        ) { datos, movimientos, _ ->
            datos?.let { estimarConsumo(it, movimientos, LocalDate.now()) } ?: EstimacionConsumo()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EstimacionConsumo())

    fun cambiarTipo(tipo: FiltroTipoHistorial) { _filtroTipo.value = tipo }
    fun cambiarDesde(fecha: LocalDate) {
        val actual = _filtroFechas.value
        if (actual.hasta?.let { fecha.isAfter(it) } == true) {
            _errorFiltro.value = "Desde no puede ser posterior a Hasta. Cambia Hasta o limpia las fechas."
            return
        }
        _filtroFechas.value = actual.copy(desde = fecha)
        _errorFiltro.value = null
    }
    fun cambiarHasta(fecha: LocalDate) {
        val actual = _filtroFechas.value
        if (actual.desde?.let { fecha.isBefore(it) } == true) {
            _errorFiltro.value = "Hasta no puede ser anterior a Desde. Cambia Desde o limpia las fechas."
            return
        }
        _filtroFechas.value = actual.copy(hasta = fecha)
        _errorFiltro.value = null
    }
    fun limpiarFiltroFechas() {
        _filtroFechas.value = FiltroFechasHistorial()
        _errorFiltro.value = null
    }
    fun limpiarFiltros() {
        limpiarFiltroFechas()
        _filtroTipo.value = FiltroTipoHistorial.TODOS
    }
    fun cargarDetalle(idSilo: Long) {
        if (idSilo <= 0L || (_idSiloActual.value == idSilo && _cargando.value)) return
        val cambia = _idSiloActual.value != idSilo
        val cargaActual = ++numeroCarga
        cargaJob?.cancel()
        if (cambia) { limpiarFiltros(); _ultimaSincronizacion.value = null }
        _idSiloActual.value = idSilo
        _cargando.value = true
        _error.value = null
        cargaJob = viewModelScope.launch {
            try {
                val local = siloRepository.obtenerSiloPorId(idSilo).first()
                if (local == null) {
                    if (numeroCarga == cargaActual) _error.value =
                        "Primero actualiza el listado de silos de esta granja para guardar sus datos."
                    return@launch
                }
                val avisos = mutableListOf<String>()
                val nivel = siloRepository.sincronizarSilosPorGranja(local.idGranja)
                if (nivel.isFailure) avisos.add(nivel.exceptionOrNull()?.message ?: "No se pudo actualizar el nivel.")
                val historial = movimientoRepository.sincronizarMovimientos(idSilo)
                if (historial.isFailure) avisos.add("No se pudo actualizar el historial. Se muestran los movimientos guardados.")
                if (numeroCarga == cargaActual) {
                    _error.value = avisos.takeIf { it.isNotEmpty() }?.joinToString("\n")
                    if (nivel.isSuccess && historial.isSuccess) _ultimaSincronizacion.value = LocalDateTime.now()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (numeroCarga == cargaActual) _error.value = "No se pudo completar la actualización del detalle."
            } finally {
                if (numeroCarga == cargaActual) _cargando.value = false
            }
        }
    }
    fun limpiarError() { _error.value = null }
}

package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FiltroFechasHistorial(
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null
)

class SiloDetailViewModel(
    private val siloRepository: SiloRepository,
    private val movimientoRepository: MovimientoRepository
) : ViewModel() {

    private val _idSiloActual = MutableStateFlow<Long?>(null)

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _filtroFechas = MutableStateFlow(FiltroFechasHistorial())
    val filtroFechas = _filtroFechas.asStateFlow()

    private val _errorFiltro = MutableStateFlow<String?>(null)
    val errorFiltro = _errorFiltro.asStateFlow()

    private var cargaJob: Job? = null
    private var numeroCarga = 0

    @OptIn(ExperimentalCoroutinesApi::class)
    val silo: StateFlow<Silo?> = _idSiloActual
        .flatMapLatest { id ->
            if (id != null) {
                siloRepository.obtenerSiloPorId(id)
            } else {
                flowOf<Silo?>(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val historial: StateFlow<List<Movimiento>> = _idSiloActual
        .flatMapLatest { id ->
            if (id != null) {
                movimientoRepository.obtenerMovimientosPorSilo(id)
            } else {
                flowOf(emptyList<Movimiento>())
            }
        }
        .combine(_filtroFechas) { movimientos, filtro ->
            movimientos.filter { movimiento ->
                val dia = movimiento.fecha.toLocalDate()

                val cumpleDesde = filtro.desde?.let {
                    !dia.isBefore(it)
                } ?: true

                val cumpleHasta = filtro.hasta?.let {
                    !dia.isAfter(it)
                } ?: true

                cumpleDesde && cumpleHasta
            }.sortedWith(
                compareByDescending<Movimiento> { it.fecha }
                    .thenByDescending { it.id }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cambiarDesde(fecha: LocalDate) {
        val actual = _filtroFechas.value
        val hasta = actual.hasta

        if (hasta != null && fecha.isAfter(hasta)) {
            _errorFiltro.value =
                "Desde no puede ser posterior a Hasta. " +
                        "Cambia primero Hasta o limpia el filtro."
            return
        }

        _filtroFechas.value = actual.copy(desde = fecha)
        _errorFiltro.value = null
    }

    fun cambiarHasta(fecha: LocalDate) {
        val actual = _filtroFechas.value
        val desde = actual.desde

        if (desde != null && fecha.isBefore(desde)) {
            _errorFiltro.value =
                "Hasta no puede ser anterior a Desde. " +
                        "Cambia primero Desde o limpia el filtro."
            return
        }

        _filtroFechas.value = actual.copy(hasta = fecha)
        _errorFiltro.value = null
    }

    fun limpiarFiltroFechas() {
        _filtroFechas.value = FiltroFechasHistorial()
        _errorFiltro.value = null
    }

    fun cargarDetalle(idSilo: Long) {
        if (idSilo <= 0L) return

        if (_idSiloActual.value == idSilo && _cargando.value) {
            return
        }

        val cambiaSilo = _idSiloActual.value != idSilo

        numeroCarga++
        val cargaActual = numeroCarga
        cargaJob?.cancel()

        if (cambiaSilo) {
            limpiarFiltroFechas()
        }

        _idSiloActual.value = idSilo
        _cargando.value = true
        _error.value = null

        cargaJob = viewModelScope.launch {
            try {
                val siloLocal = siloRepository
                    .obtenerSiloPorId(idSilo)
                    .first()

                if (siloLocal == null) {
                    if (numeroCarga == cargaActual) {
                        _error.value =
                            "Primero actualiza el listado de silos " +
                                    "de esta granja para guardar sus datos."
                    }
                    return@launch
                }

                val avisos = mutableListOf<String>()

                val resultadoSilo =
                    siloRepository.sincronizarSilosPorGranja(
                        siloLocal.idGranja
                    )

                if (resultadoSilo.isFailure) {
                    avisos.add(
                        resultadoSilo.exceptionOrNull()?.message
                            ?: "No se pudo actualizar el nivel del silo."
                    )
                }

                val resultadoHistorial =
                    movimientoRepository.sincronizarMovimientos(idSilo)

                if (resultadoHistorial.isFailure) {
                    avisos.add(
                        "No se pudo actualizar el historial. " +
                                "Se muestran los movimientos guardados."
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
                        "No se pudo completar la actualización del detalle."
                }
            } finally {
                if (numeroCarga == cargaActual) {
                    _cargando.value = false
                }
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
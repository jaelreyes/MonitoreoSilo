package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class ResumenUiState(
    val totalSilos: Int = 0,
    val silosCriticos: Int = 0,
    val silosAdvertencia: Int = 0,
    val alimentoDisponible: Double = 0.0,
    val capacidadTotal: Double = 0.0,
    val consumo7Dias: Double = 0.0,
    val cargas7Dias: Double = 0.0,
    val descargas7Dias: Double = 0.0,
    val movimientos7Dias: Int = 0,
    val fechaCorte: LocalDateTime = LocalDateTime.now()
) {
    val porcentajeOcupacion: Double
        get() = if (capacidadTotal > 0) {
            (alimentoDisponible / capacidadTotal * 100)
                .coerceIn(0.0, 100.0)
        } else {
            0.0
        }
}

class ResumenViewModel(
    private val siloRepository: SiloRepository,
    private val movimientoRepository: MovimientoRepository
) : ViewModel() {

    private val _idGranja = MutableStateFlow<Long?>(null)
    private val _fechaCorte = MutableStateFlow(LocalDateTime.now())

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val resumen: StateFlow<ResumenUiState> = _idGranja
        .flatMapLatest { idGranja ->
            if (idGranja == null) {
                flowOf(ResumenUiState())
            } else {
                combine(
                    siloRepository.obtenerSilosPorGranja(idGranja),
                    movimientoRepository.obtenerMovimientosPorGranja(idGranja),
                    _fechaCorte
                ) { silos, movimientos, fechaCorte ->

                    val desde = fechaCorte.minusDays(7)

                    val recientes = movimientos.filter {
                        !it.fecha.isBefore(desde) &&
                                !it.fecha.isAfter(fechaCorte)
                    }

                    ResumenUiState(
                        totalSilos = silos.size,

                        silosCriticos = silos.count {
                            it.estadoSilo == EstadoSilo.CRITICO
                        },

                        silosAdvertencia = silos.count {
                            it.estadoSilo == EstadoSilo.ADVERTENCIA
                        },

                        alimentoDisponible = silos.sumOf {
                            it.nivelActual
                        },

                        capacidadTotal = silos.sumOf {
                            it.capacidadTotal
                        },

                        consumo7Dias = recientes
                            .filter {
                                it.tipoMovimiento == TipoMovimiento.CONSUMO
                            }
                            .sumOf { it.cantidad },

                        cargas7Dias = recientes
                            .filter {
                                it.tipoMovimiento == TipoMovimiento.CARGA
                            }
                            .sumOf { it.cantidad },

                        descargas7Dias = recientes
                            .filter {
                                it.tipoMovimiento == TipoMovimiento.DESCARGA
                            }
                            .sumOf { it.cantidad },

                        movimientos7Dias = recientes.size,

                        fechaCorte = fechaCorte
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ResumenUiState()
        )

    fun cargarResumen(idGranja: Long) {
        if (_cargando.value) return

        _idGranja.value = idGranja
        _fechaCorte.value = LocalDateTime.now()
        _cargando.value = true
        _error.value = null

        viewModelScope.launch {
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

                val silos = siloRepository
                    .obtenerSilosPorGranja(idGranja)
                    .first()

                var historialesConError = 0

                for (silo in silos) {
                    val resultado =
                        movimientoRepository.sincronizarMovimientos(silo.id)

                    if (resultado.isFailure) {
                        historialesConError++
                    }
                }

                if (historialesConError > 0) {
                    avisos.add(
                        "No se pudo actualizar el historial de " +
                                "$historialesConError silo(s). " +
                                "Los totales utilizan los movimientos guardados."
                    )
                }

                _fechaCorte.value = LocalDateTime.now()

                _error.value = avisos
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value =
                    "No se pudo completar la actualización del resumen. " +
                            "Se mantienen los datos guardados."
            } finally {
                _cargando.value = false
            }
        }
    }
    fun limpiarError() {
        _error.value = null
    }
}
package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.EstimacionConsumo
import com.example.monitoreosilo.model.estimarConsumo
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime

data class ResumenUiState(
    val idGranja: Long? = null,
    val idSiloSeleccionado: Long? = null,
    val silosDisponibles: List<Silo> = emptyList(),
    val totalSilos: Int = 0,
    val silosCriticos: Int = 0,
    val silosAdvertencia: Int = 0,
    val alimentoDisponible: Double = 0.0,
    val capacidadTotal: Double = 0.0,
    val consumo7Dias: Double = 0.0,
    val cargas7Dias: Double = 0.0,
    val descargas7Dias: Double = 0.0,
    val movimientos7Dias: Int = 0,
    val fechaCorte: LocalDateTime = LocalDateTime.now(),
    val estimaciones: Map<Long, EstimacionConsumo> = emptyMap()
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
    private val movimientoRepository: MovimientoRepository,
    private val granjaRepository: GranjaRepository
) : ViewModel() {

    private val _idGranja = MutableStateFlow<Long?>(null)
    val idGranjaSeleccionada = _idGranja.asStateFlow()

    private val _idSilo = MutableStateFlow<Long?>(null)
    private val _fechaCorte = MutableStateFlow(LocalDateTime.now())

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var cargaJob: Job? = null
    private var numeroCarga = 0

    val granjas: StateFlow<List<Granja>> = granjaRepository
        .obtenerGranjas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val resumen: StateFlow<ResumenUiState> = _idGranja
        .flatMapLatest { idGranja ->
            if (idGranja == null) {
                flowOf(ResumenUiState())
            } else {
                combine(
                    siloRepository.obtenerSilosPorGranja(idGranja),
                    movimientoRepository.obtenerMovimientosPorGranja(idGranja),
                    _fechaCorte,
                    _idSilo
                ) { silos, movimientos, fechaCorte, idSilo ->
                    val seleccion = if (idSilo == null) {
                        silos
                    } else {
                        silos.filter { it.id == idSilo }
                    }

                    val idsSeleccionados = seleccion
                        .map { it.id }
                        .toSet()

                    val desde = fechaCorte.minusDays(7)

                    val recientes = movimientos.filter {
                        it.idSilo in idsSeleccionados &&
                                !it.fecha.isBefore(desde) &&
                                !it.fecha.isAfter(fechaCorte)
                    }

                    ResumenUiState(
                        idGranja = idGranja,
                        idSiloSeleccionado = idSilo,
                        silosDisponibles = silos.sortedBy { it.codigo },
                        totalSilos = seleccion.size,
                        silosCriticos = seleccion.count {
                            it.estadoSilo == EstadoSilo.CRITICO
                        },
                        silosAdvertencia = seleccion.count {
                            it.estadoSilo == EstadoSilo.ADVERTENCIA
                        },
                        alimentoDisponible = seleccion.sumOf {
                            it.nivelActual
                        },
                        capacidadTotal = seleccion.sumOf {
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
                        fechaCorte = fechaCorte,
                        estimaciones = seleccion.associate { it.id to estimarConsumo(it, movimientos, fechaCorte.toLocalDate()) }
                    )
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ResumenUiState()
        )

    fun iniciar(idGranjaInicial: Long) {
        // Conservamos la selección al volver a la pantalla.
        if (_idGranja.value == null && idGranjaInicial > 0L) {
            cargarResumen(idGranjaInicial)
        }
    }

    fun seleccionarGranja(idGranja: Long) {
        if (idGranja <= 0L || idGranja == _idGranja.value) return
        cargarResumen(idGranja)
    }

    fun seleccionarSilo(idSilo: Long?) {
        if (
            idSilo != null &&
            resumen.value.silosDisponibles.none { it.id == idSilo }
        ) {
            return
        }

        _idSilo.value = idSilo
    }

    fun actualizar() {
        _idGranja.value?.let { cargarResumen(it) }
    }

    fun cargarResumen(idGranja: Long) {
        if (idGranja <= 0L) return

        if (_idGranja.value == idGranja && _cargando.value) {
            return
        }

        val cambiaGranja = _idGranja.value != idGranja

        numeroCarga++
        val cargaActual = numeroCarga

        cargaJob?.cancel()

        if (cambiaGranja) {
            _idSilo.value = null
        }

        _idGranja.value = idGranja
        _fechaCorte.value = LocalDateTime.now()
        _cargando.value = true
        _error.value = null

        cargaJob = viewModelScope.launch {
            try {
                val avisos = mutableListOf<String>()

                val resultadoGranjas =
                    granjaRepository.sincronizarGranjas()

                if (resultadoGranjas.isFailure) {
                    avisos.add(
                        resultadoGranjas.exceptionOrNull()?.message
                            ?: "No se pudieron actualizar las granjas."
                    )
                }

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
                                "Se utilizan los movimientos guardados."
                    )
                }

                if (numeroCarga == cargaActual) {
                    val seleccionado = _idSilo.value

                    if (
                        seleccionado != null &&
                        silos.none { it.id == seleccionado }
                    ) {
                        _idSilo.value = null
                    }

                    _fechaCorte.value = LocalDateTime.now()
                    _error.value = avisos
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString("\n")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (numeroCarga == cargaActual) {
                    _error.value =
                        "No se pudo completar la actualización. " +
                                "Se mantienen los datos guardados."
                }
            } finally {
                if (numeroCarga == cargaActual) {
                    _cargando.value = false
                }
            }
        }
    }

    suspend fun generarReporteCsv(
        idGranja: Long,
        idSilo: Long? = null
    ): String {
        require(idGranja > 0L) {
            "Debes seleccionar una granja válida"
        }

        val silosGranja = siloRepository
            .obtenerSilosPorGranja(idGranja)
            .first()

        val seleccion = if (idSilo == null) {
            silosGranja
        } else {
            silosGranja.filter { it.id == idSilo }
        }.sortedBy { it.codigo }

        check(seleccion.isNotEmpty()) {
            "No hay datos guardados para la selección"
        }

        val nombreGranja = granjaRepository
            .obtenerGranjas()
            .first()
            .firstOrNull { it.id == idGranja }
            ?.nombre
            ?: "Granja $idGranja"

        fun escapar(valor: String): String {
            return "\"" + valor.replace("\"", "\"\"") + "\""
        }

        return buildString {
            appendLine(
                "id_granja;granja;id_silo;codigo;capacidad_kg;" +
                        "disponible_kg;porcentaje;estado;fecha_actualizacion"
            )

            for (silo in seleccion) {
                val porcentaje = if (silo.capacidadTotal > 0) {
                    silo.nivelActual / silo.capacidadTotal * 100
                } else {
                    0.0
                }

                val fila = listOf(
                    silo.idGranja.toString(),
                    nombreGranja,
                    silo.id.toString(),
                    silo.codigo,
                    silo.capacidadTotal.toString(),
                    silo.nivelActual.toString(),
                    porcentaje.toString(),
                    silo.estadoSilo.name,
                    silo.fechaActualizacion.toString()
                )

                appendLine(
                    fila.joinToString(";") { escapar(it) }
                )
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
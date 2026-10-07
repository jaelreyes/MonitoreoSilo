package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SiloDetailViewModel(
    private val siloRepository: SiloRepository,
    private val movimientoRepository: MovimientoRepository
) : ViewModel() {

    private val _idSiloActual = MutableStateFlow<Long?>(null)

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val silo: StateFlow<Silo?> = _idSiloActual
        .flatMapLatest { id ->
            if (id != null) {
                siloRepository.obtenerSiloPorId(id)
            } else {
                flowOf(null)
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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cargarDetalle(idSilo: Long) {
        if (_cargando.value) return

        _idSiloActual.value = idSilo
        _cargando.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val siloLocal = siloRepository
                    .obtenerSiloPorId(idSilo)
                    .first()

                if (siloLocal == null) {
                    _error.value =
                        "Primero actualiza el listado de silos " +
                                "de esta granja para guardar sus datos."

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

                _error.value = avisos
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value =
                    "No se pudo completar la actualización del detalle."
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
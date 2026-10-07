package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MovimientoViewModel(
    private val movimientoRepository: MovimientoRepository,
    private val siloRepository: SiloRepository
) : ViewModel() {

    private val _guardando = MutableStateFlow(false)
    val guardando = _guardando.asStateFlow()

    private val _resultado = MutableStateFlow<Boolean?>(null)
    val resultado = _resultado.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun registrarMovimiento(
        idSilo: Long,
        tipo: TipoMovimiento,
        cantidad: Double,
        idUsuario: Long
    ) {
        if (_guardando.value) return

        _error.value = null
        _resultado.value = null

        if (!cantidad.isFinite() || cantidad <= 0) {
            _error.value = "La cantidad debe ser mayor a cero"
            return
        }

        _guardando.value = true

        viewModelScope.launch {
            try {
                val request = NuevoMovimientoRequest(
                    idSilo = idSilo,
                    tipoMovimiento = tipo.name,
                    cantidad = cantidad,
                    idUsuario = idUsuario
                )

                val respuesta =
                    movimientoRepository.registrarMovimiento(request)

                if (respuesta.isFailure) {
                    _error.value = respuesta.exceptionOrNull()?.message
                        ?: "No se pudo guardar el movimiento"

                    return@launch
                }

                // El movimiento ya fue guardado en el servidor.
                try {
                    movimientoRepository.sincronizarMovimientos(idSilo)

                    val siloLocal = siloRepository
                        .obtenerSiloPorId(idSilo)
                        .first()

                    if (siloLocal != null) {
                        siloRepository.sincronizarSilosPorGranja(
                            siloLocal.idGranja
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Una falla al refrescar no anula el guardado.
                    // Evitamos que el usuario repita el movimiento.
                }

                _resultado.value = true

            } finally {
                _guardando.value = false
            }
        }
    }

    fun registrarDesdeFormulario(
        idSilo: Long,
        tipo: TipoMovimiento,
        cantidadTexto: String,
        idUsuario: Long
    ) {
        val cantidad = cantidadTexto
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()

        if (cantidad == null || !cantidad.isFinite() || cantidad <= 0) {
            _error.value = "Ingresa una cantidad válida mayor a cero"
            return
        }

        registrarMovimiento(
            idSilo = idSilo,
            tipo = tipo,
            cantidad = cantidad,
            idUsuario = idUsuario
        )
    }

    fun limpiarError() {
        _error.value = null
    }

    fun resetearResultado() {
        _resultado.value = null
    }
}
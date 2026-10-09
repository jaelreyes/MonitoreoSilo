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

    private val _errorCantidad = MutableStateFlow<String?>(null)
    val errorCantidad = _errorCantidad.asStateFlow()

    private fun convertirCantidad(texto: String): Double? {
        return texto
            .trim()
            .replace(',', '.')
            .toDoubleOrNull()
    }

    fun validarCantidad(cantidadTexto: String): Boolean {
        val cantidad = convertirCantidad(cantidadTexto)

        _errorCantidad.value = when {
            cantidadTexto.isBlank() ->
                "Ingresa la cantidad."

            cantidad == null || !cantidad.isFinite() ->
                "Ingresa un número válido. Ejemplo: 100,5."

            cantidad <= 0 ->
                "La cantidad debe ser mayor a cero."

            else -> null
        }

        return _errorCantidad.value == null
    }

    fun registrarMovimiento(
        idSilo: Long,
        tipo: TipoMovimiento,
        cantidad: Double,
        idUsuario: Long
    ) {
        if (_guardando.value) return

        limpiarError()
        _resultado.value = null

        if (!cantidad.isFinite() || cantidad <= 0) {
            _errorCantidad.value =
                "La cantidad debe ser un número válido mayor a cero."
            return
        }

        if (idSilo <= 0L || idUsuario <= 0L) {
            _error.value =
                "No se pudo identificar el silo o el usuario."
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
                        ?: "No se pudo guardar el movimiento."
                    return@launch
                }

                // El servidor ya confirmó el guardado.
                // Una falla al refrescar no debe pedir otro registro.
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
                    // El guardado sigue siendo exitoso.
                }

                _resultado.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value =
                    "No se pudo completar la solicitud. " +
                            "Revisa el historial antes de intentar nuevamente."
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
        if (_guardando.value) return

        _error.value = null

        if (!validarCantidad(cantidadTexto)) return

        val cantidad = convertirCantidad(cantidadTexto) ?: return

        registrarMovimiento(
            idSilo = idSilo,
            tipo = tipo,
            cantidad = cantidad,
            idUsuario = idUsuario
        )
    }

    fun limpiarErrorCantidad() {
        _errorCantidad.value = null
        _error.value = null
    }

    fun limpiarError() {
        _error.value = null
        _errorCantidad.value = null
    }

    fun resetearResultado() {
        _resultado.value = null
    }
}
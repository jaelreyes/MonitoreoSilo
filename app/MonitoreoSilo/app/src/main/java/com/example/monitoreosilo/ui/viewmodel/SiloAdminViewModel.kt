
package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.network.ActualizarSiloRequest
import com.example.monitoreosilo.network.NuevoSiloRequest
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SiloAdminViewModel(
    private val siloRepository: SiloRepository
) : ViewModel() {

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje = _mensaje.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _errorFormulario = MutableStateFlow<String?>(null)
    val errorFormulario = _errorFormulario.asStateFlow()

    fun crearSilo(
        idGranja: Long,
        codigo: String,
        tipoAlimento: String,
        capacidadTotal: Double,
        nivelActual: Double
    ) {
        if (!_cargando.compareAndSet(false, true)) return
        _errorFormulario.value = null
        viewModelScope.launch {
            _error.value = null
            _mensaje.value = null

            try {
                val datos = NuevoSiloRequest(
                    idGranja = idGranja,
                    codigo = codigo.trim(),
                    tipoAlimento = tipoAlimento.trim(),
                    capacidadTotal = capacidadTotal,
                    nivelActual = nivelActual
                )

                val resultado = siloRepository.crearSilo(datos)

                if (resultado.isSuccess) {
                    _mensaje.value = "Silo creado correctamente."
                } else {
                    _error.value =
                        resultado.exceptionOrNull()?.message
                            ?: "No se pudo crear el silo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo crear el silo. Revisa tu conexión."
            } finally {
                _errorFormulario.value = _error.value
                _cargando.value = false
            }
        }
    }

    fun actualizarSilo(
        id: Long,
        idGranja: Long,
        codigo: String,
        tipoAlimento: String,
        capacidadTotal: Double
    ) {
        if (!_cargando.compareAndSet(false, true)) return
        _errorFormulario.value = null
        viewModelScope.launch {
            _error.value = null
            _mensaje.value = null

            try {
                val datos = ActualizarSiloRequest(
                    codigo = codigo.trim(),
                    tipoAlimento = tipoAlimento.trim(),
                    capacidadTotal = capacidadTotal
                )

                val resultado = siloRepository.actualizarSilo(
                    id = id,
                    idGranja = idGranja,
                    datos = datos
                )

                if (resultado.isSuccess) {
                    _mensaje.value = "Silo actualizado correctamente."
                } else {
                    _error.value =
                        resultado.exceptionOrNull()?.message
                            ?: "No se pudo actualizar el silo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo actualizar el silo. Revisa tu conexión."
            } finally {
                _errorFormulario.value = _error.value
                _cargando.value = false
            }
        }
    }

    fun eliminarSilo(id: Long) {
        if (!_cargando.compareAndSet(false, true)) return
        _errorFormulario.value = null
        viewModelScope.launch {
            _error.value = null
            _mensaje.value = null

            try {
                val resultado = siloRepository.eliminarSilo(id)

                if (resultado.isSuccess) {
                    _mensaje.value = "Silo eliminado correctamente."
                } else {
                    _error.value =
                        resultado.exceptionOrNull()?.message
                            ?: "No se pudo eliminar el silo."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo eliminar el silo. Revisa tu conexión."
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarMensajes() {
        _errorFormulario.value = null
        _mensaje.value = null
        _error.value = null
    }
}

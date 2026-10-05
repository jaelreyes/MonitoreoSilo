package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.repository.MovimientoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MovimientoViewModel(
    private val movimientoRepository: MovimientoRepository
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
        if (cantidad <= 0) {
            _error.value = "La cantidad debe ser mayor a cero"
            return
        }

        viewModelScope.launch {
            _guardando.value = true
            _error.value = null

            val request = NuevoMovimientoRequest(
                idSilo = idSilo,
                tipoMovimiento = tipo.name,
                cantidad = cantidad,
                idUsuario = idUsuario
            )

            val exito = movimientoRepository.registrarMovimiento(request)

            if (exito) {
                // Refrescamos Room con los datos actualizados del backend (incluye el movimiento recién creado)
                movimientoRepository.sincronizarMovimientos(idSilo)
                _guardando.value = false
                _resultado.value = true
            } else {
                _guardando.value = false
                _error.value = "No se pudo registrar. Verifica tu conexión."
            }
        }
    }

    fun resetearResultado() {
        _resultado.value = null
    }
}
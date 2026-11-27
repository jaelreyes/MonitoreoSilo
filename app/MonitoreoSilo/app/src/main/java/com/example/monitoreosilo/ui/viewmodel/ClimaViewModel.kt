package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.network.ClimaDto
import com.example.monitoreosilo.repository.ClimaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ClimaViewModel(
    private val repository: ClimaRepository =
        ClimaRepository()
) : ViewModel() {

    private val _clima = MutableStateFlow<ClimaDto?>(null)
    val clima = _clima.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun obtenerClima(
        latitud: Double,
        longitud: Double
    ) {

        if (_cargando.value) return

        viewModelScope.launch {

            _cargando.value = true
            _error.value = null

            try {

                _clima.value = repository.obtenerClima(
                    latitud,
                    longitud
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _error.value = "No se pudo obtener el clima"

            } finally {

                _cargando.value = false
            }
        }
    }
}
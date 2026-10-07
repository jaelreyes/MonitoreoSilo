package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.repository.GranjaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GranjaViewModel(
    private val granjaRepository: GranjaRepository
) : ViewModel() {

    val granjas: StateFlow<List<Granja>> = granjaRepository
        .obtenerGranjas()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    fun cargarGranjas() {
        if (_cargando.value) return

        _cargando.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val resultado =
                    granjaRepository.sincronizarGranjas()

                if (resultado.isFailure) {
                    _error.value = resultado.exceptionOrNull()?.message
                        ?: "No se pudieron actualizar las granjas"
                }
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
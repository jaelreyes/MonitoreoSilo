package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SiloDetailViewModel(
    private val siloRepository: SiloRepository,
    private val movimientoRepository: MovimientoRepository
) : ViewModel() {

    private val _idSiloActual = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val silo: StateFlow<Silo?> = _idSiloActual
        .flatMapLatest { id ->
            if (id != null) siloRepository.obtenerSiloPorId(id) else flowOf(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val historial: StateFlow<List<Movimiento>> = _idSiloActual
        .flatMapLatest { id ->
            if (id != null) movimientoRepository.obtenerMovimientosPorSilo(id) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun cargarDetalle(idSilo: Long) {
        _idSiloActual.value = idSilo
        viewModelScope.launch {
            movimientoRepository.sincronizarMovimientos(idSilo)
        }
    }
}
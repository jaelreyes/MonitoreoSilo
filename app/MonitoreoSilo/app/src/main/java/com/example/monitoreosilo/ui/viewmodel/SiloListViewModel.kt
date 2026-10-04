package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SiloListViewModel(
    private val siloRepository: SiloRepository
) : ViewModel() {

    private val _idGranjaActual = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val silos: StateFlow<List<Silo>> = _idGranjaActual
        .flatMapLatest { idGranja ->
            if (idGranja != null) siloRepository.obtenerSilosPorGranja(idGranja)
            else flowOf(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    fun cargarSilos(idGranja: Long) {
        _idGranjaActual.value = idGranja
        viewModelScope.launch {
            _cargando.value = true
            siloRepository.sincronizarSilosPorGranja(idGranja)
            _cargando.value = false
        }
    }
}
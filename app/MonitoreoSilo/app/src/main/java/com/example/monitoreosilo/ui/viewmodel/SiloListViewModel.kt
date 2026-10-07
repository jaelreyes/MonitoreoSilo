package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SiloListViewModel(
    private val siloRepository: SiloRepository
) : ViewModel() {

    private val _idGranjaActual = MutableStateFlow<Long?>(null)

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private var cargaJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val silos: StateFlow<List<Silo>> = _idGranjaActual
        .flatMapLatest { idGranja ->
            if (idGranja != null) {
                siloRepository.obtenerSilosPorGranja(idGranja)
            } else {
                flowOf(emptyList<Silo>())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cargarSilos(idGranja: Long) {
        if (
            _idGranjaActual.value == idGranja &&
            _cargando.value
        ) {
            return
        }

        _idGranjaActual.value = idGranja
        cargaJob?.cancel()
        _error.value = null

        cargaJob = viewModelScope.launch {
            _cargando.value = true

            try {
                val resultado =
                    siloRepository.sincronizarSilosPorGranja(idGranja)

                if (
                    resultado.isFailure &&
                    _idGranjaActual.value == idGranja
                ) {
                    _error.value = resultado.exceptionOrNull()?.message
                        ?: "No se pudieron actualizar los silos"
                }
            } finally {
                if (_idGranjaActual.value == idGranja) {
                    _cargando.value = false
                }
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
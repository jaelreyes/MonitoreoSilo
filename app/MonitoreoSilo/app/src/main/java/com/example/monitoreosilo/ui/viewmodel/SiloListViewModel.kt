package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class SiloListViewModel(private val siloRepository: SiloRepository) : ViewModel() {
    private val _idGranjaActual = MutableStateFlow<Long?>(null)
    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _ultimaSincronizacion = MutableStateFlow<LocalDateTime?>(null)
    val ultimaSincronizacion = _ultimaSincronizacion.asStateFlow()
    private var cargaJob: Job? = null
    private var numeroCarga = 0
    @OptIn(ExperimentalCoroutinesApi::class)
    val silos: StateFlow<List<Silo>> = _idGranjaActual.flatMapLatest { id ->
        if (id != null) siloRepository.obtenerSilosPorGranja(id) else flowOf(emptyList<Silo>())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun cargarSilos(idGranja: Long) {
        if (idGranja <= 0L || (_idGranjaActual.value == idGranja && _cargando.value)) return
        val carga = ++numeroCarga
        cargaJob?.cancel()
        if (_idGranjaActual.value != idGranja) _ultimaSincronizacion.value = null
        _idGranjaActual.value = idGranja
        _cargando.value = true
        _error.value = null
        cargaJob = viewModelScope.launch {
            try {
                val resultado = siloRepository.sincronizarSilosPorGranja(idGranja)
                if (numeroCarga == carga) {
                    if (resultado.isSuccess) _ultimaSincronizacion.value = LocalDateTime.now()
                    else _error.value = resultado.exceptionOrNull()?.message ?: "No se pudieron actualizar los silos."
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                if (numeroCarga == carga) _error.value = "No se pudo completar la actualización de los silos."
            } finally {
                if (numeroCarga == carga) _cargando.value = false
            }
        }
    }
    fun limpiarError() { _error.value = null }
}

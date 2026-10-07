package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AlertaViewModel(
    private val alertaRepository: AlertaRepository,
    private val siloRepository: SiloRepository
) : ViewModel() {

    private val _idGranja = MutableStateFlow<Long?>(null)

    private val _soloPendientes = MutableStateFlow(false)
    val soloPendientes = _soloPendientes.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _marcando = MutableStateFlow<Set<Long>>(emptySet())
    val marcando = _marcando.asStateFlow()

    private var cargaJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    val alertas: StateFlow<List<Alerta>> = _idGranja
        .flatMapLatest { idGranja ->
            if (idGranja != null) {
                alertaRepository.obtenerAlertasPorGranja(idGranja)
            } else {
                flowOf(emptyList<Alerta>())
            }
        }
        .combine(_soloPendientes) { lista, soloPendientes ->
            if (soloPendientes) {
                lista.filter { !it.leida }
            } else {
                lista
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun cargarAlertas(idGranja: Long) {
        if (_idGranja.value == idGranja && _cargando.value) {
            return
        }

        _idGranja.value = idGranja
        cargaJob?.cancel()
        _error.value = null

        cargaJob = viewModelScope.launch {
            _cargando.value = true

            try {
                val avisos = mutableListOf<String>()

                val resultadoSilos =
                    siloRepository.sincronizarSilosPorGranja(idGranja)

                if (resultadoSilos.isFailure) {
                    avisos.add(
                        resultadoSilos.exceptionOrNull()?.message
                            ?: "No se pudieron actualizar los silos."
                    )
                }

                val resultadoAlertas =
                    alertaRepository.sincronizarAlertas()

                if (resultadoAlertas.isFailure) {
                    avisos.add(
                        resultadoAlertas.exceptionOrNull()?.message
                            ?: "No se pudieron actualizar las alertas."
                    )
                }

                if (_idGranja.value == idGranja) {
                    _error.value = avisos
                        .takeIf { it.isNotEmpty() }
                        ?.joinToString("\n")
                }

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_idGranja.value == idGranja) {
                    _error.value =
                        "No se pudo completar la actualización de las alertas."
                }
            } finally {
                if (_idGranja.value == idGranja) {
                    _cargando.value = false
                }
            }
        }
    }

    fun cambiarFiltro(soloPendientes: Boolean) {
        _soloPendientes.value = soloPendientes
    }

    fun marcarLeida(idAlerta: Long) {
        if (idAlerta in _marcando.value) return

        _marcando.value = _marcando.value + idAlerta
        _error.value = null

        viewModelScope.launch {
            try {
                val resultado =
                    alertaRepository.marcarLeida(idAlerta)

                if (resultado.isFailure) {
                    _error.value = resultado.exceptionOrNull()?.message
                        ?: "No se pudo marcar la alerta como leída"
                }
            } finally {
                _marcando.value = _marcando.value - idAlerta
            }
        }
    }

    fun limpiarError() {
        _error.value = null
    }
}
package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SeleccionMovimientoViewModel(
    private val granjaRepository: GranjaRepository,
    private val siloRepository: SiloRepository
) : ViewModel() {
    private val _idGranja = MutableStateFlow(0L)
    val idGranja = _idGranja.asStateFlow()
    private val _idSilo = MutableStateFlow<Long?>(null)
    val idSilo = _idSilo.asStateFlow()
    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private var usuarioActual: Usuario? = null
    private var trabajo: Job? = null
    private var numeroCarga = 0
    val granjas = granjaRepository.obtenerGranjas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<Granja>())
    @OptIn(ExperimentalCoroutinesApi::class)
    val silos = _idGranja.flatMapLatest { id ->
        if (id > 0) siloRepository.obtenerSilosPorGranja(id) else flowOf(emptyList<Silo>())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun iniciar(usuario: Usuario, idInicial: Long) {
        if (usuarioActual?.id == usuario.id) return
        usuarioActual = usuario
        val id = if (usuario.rol == RolUsuario.OPERARIO) usuario.idGranja
            else idInicial.takeIf { it > 0 } ?: usuario.idGranja
        _idGranja.value = id
        _idSilo.value = null
        actualizar()
    }
    fun seleccionarGranja(id: Long) {
        val usuario = usuarioActual ?: return
        if (usuario.rol != RolUsuario.JEFATURA || id <= 0 || id == _idGranja.value) return
        _idGranja.value = id
        _idSilo.value = null
        actualizar()
    }
    fun seleccionarSilo(id: Long) {
        if (silos.value.any { it.id == id && it.idGranja == _idGranja.value }) _idSilo.value = id
    }
    fun actualizar() {
        val usuario = usuarioActual ?: return
        if (usuario.rol != RolUsuario.OPERARIO && usuario.rol != RolUsuario.JEFATURA) return
        val id = _idGranja.value
        if (id <= 0) return
        val carga = ++numeroCarga
        trabajo?.cancel()
        _cargando.value = true
        _error.value = null
        trabajo = viewModelScope.launch {
            try {
                val avisos = mutableListOf<String>()
                val granjas = granjaRepository.sincronizarGranjas()
                if (granjas.isFailure) avisos.add(granjas.exceptionOrNull()?.message ?: "No se pudieron actualizar las granjas.")
                val silos = siloRepository.sincronizarSilosPorGranja(id)
                if (silos.isFailure) avisos.add(silos.exceptionOrNull()?.message ?: "No se pudieron actualizar los silos.")
                if (numeroCarga == carga) _error.value = avisos.takeIf { it.isNotEmpty() }?.joinToString("\n")
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { if (numeroCarga == carga) _error.value = "No se pudo actualizar la selección." }
            finally { if (numeroCarga == carga) _cargando.value = false }
        }
    }
    fun limpiarError() { _error.value = null }
}

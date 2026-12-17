package com.example.monitoreosilo.ui.viewmodel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.SeguimientoSilo
import com.example.monitoreosilo.network.NuevoSeguimientoRequest
import com.example.monitoreosilo.repository.SeguimientoRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SeguimientoViewModel(
    private val repository: SeguimientoRepository,
    private val silos: com.example.monitoreosilo.repository.SiloRepository,
    private val granjas: com.example.monitoreosilo.repository.GranjaRepository
) : ViewModel() {
    private val id = MutableStateFlow<Long?>(null)
    private val _ocupado = MutableStateFlow(false)
    val ocupado = _ocupado.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje = _mensaje.asStateFlow()
    @OptIn(ExperimentalCoroutinesApi::class)
    val casos = id.flatMapLatest { if (it == null) flowOf(emptyList<SeguimientoSilo>()) else repository.obtener(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    @OptIn(ExperimentalCoroutinesApi::class)
    private val siloActual = id.flatMapLatest { seleccionado ->
        if (seleccionado == null) flowOf(null) else silos.obtenerSiloPorId(seleccionado)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val encabezado = id.flatMapLatest { seleccionado ->
        if (seleccionado == null) flowOf("") else combine(siloActual, granjas.obtenerGranjas()) { silo, lista ->
            silo?.takeIf { it.id == seleccionado }?.let { "${lista.firstOrNull { g -> g.id == it.idGranja }?.nombre ?: "Granja #${it.idGranja}"} · ${it.codigo}" } ?: "Silo #$seleccionado"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    fun cargar(idSilo: Long) {
        if (_ocupado.value || idSilo <= 0) return
        if (id.value != idSilo) limpiarMensaje()
        id.value = idSilo
        ejecutar { repository.sincronizar(idSilo) }
    }
    private val _campos = MutableStateFlow(ErroresSeguimiento())
    val campos = _campos.asStateFlow()
    fun corregir(errores: ErroresSeguimiento) {
        if (_error.value == _campos.value.primero) _error.value = null
        _campos.value = errores
    }
    private fun aceptar(errores: ErroresSeguimiento): Boolean {
        if (_ocupado.value) return false
        _campos.value = errores
        _error.value = errores.primero
        return errores.primero == null
    }
    fun crear(tipo: String, descripcion: String, fecha: String?, cantidadTexto: String = "") {
        val silo = id.value ?: return
        val capacidad = siloActual.value?.takeIf { it.id == silo }?.capacidadTotal
        if (!aceptar(validarSeguimiento(tipo, descripcion, fecha, cantidadTexto, capacidad))) return
        val cantidad = if (tipo == "REPOSICION") cantidadTexto.trim().replace(',', '.').toDoubleOrNull() else null
        ejecutar(if (tipo == "REPOSICION") "Reposición programada." else "Problema reportado.") {
            repository.crear(NuevoSeguimientoRequest(silo, tipo, descripcion.trim(), if (tipo == "REPOSICION") fecha else null, cantidad))
        }
    }
    fun cerrar(idCaso: Long, respuesta: String) {
        if (!aceptar(validarCierre(respuesta))) return
        ejecutar("Seguimiento actualizado.") { repository.cerrar(idCaso, respuesta.trim()) }
    }
    fun limpiarMensaje() {
        _mensaje.value = null
        corregir(ErroresSeguimiento())
    }
    private fun ejecutar(mensaje: String? = null, accion: suspend () -> Result<Unit>) {
        if (_ocupado.value) return
        _ocupado.value = true; _error.value = null; _mensaje.value = null
        viewModelScope.launch {
            try {
                val r = accion()
                if (r.isFailure) _error.value = r.exceptionOrNull()?.message ?: "No se pudo completar la operación."
                else _mensaje.value = mensaje
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { _error.value = "No se pudo completar la operación." }
            finally { _ocupado.value = false }
        }
    }
}

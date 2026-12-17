package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.repository.SeguimientoRepository
import com.example.monitoreosilo.model.cantidadPendiente
import com.example.monitoreosilo.model.SeguimientoSilo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MovimientoFormularioUiState(
    val idSilo: Long = 0,
    val idUsuario: Long = 0,
    val tipo: TipoMovimiento = TipoMovimiento.CARGA,
    val cantidadTexto: String = "",
    val observaciones: String = "",
    val idReposicion: Long? = null
) {
    val errorObservaciones get() = if (observaciones.length > 500) "Máximo 500 caracteres." else null
}

data class MovimientoErrores(val cantidad: String? = null, val general: String? = null)

class MovimientoViewModel(
    private val movimientoRepository: MovimientoRepository,
    private val siloRepository: SiloRepository,
    private val granjaRepository: GranjaRepository,
    private val seguimientoRepository: SeguimientoRepository
) : ViewModel() {
    private val _formulario = MutableStateFlow(MovimientoFormularioUiState())
    val formulario = _formulario.asStateFlow()

    private var reposicionInicialAplicada: Long? = null
    fun iniciarFormulario(idSilo: Long, idUsuario: Long, idReposicionInicial: Long? = null) {
        if (_formulario.value.idSilo != idSilo || _formulario.value.idUsuario != idUsuario) {
            _formulario.value = MovimientoFormularioUiState(idSilo, idUsuario)
            reposicionInicialAplicada = null
            limpiarError()
            resetearResultado()
        }
        if (idReposicionInicial != null && reposicionInicialAplicada != idReposicionInicial) {
            _formulario.value = _formulario.value.copy(tipo = TipoMovimiento.CARGA, idReposicion = idReposicionInicial)
            reposicionInicialAplicada = idReposicionInicial
        }
        cargarContexto(idSilo)
    }
    fun cambiarCantidad(texto: String) {
        if (_guardando.value) return
        _formulario.value = _formulario.value.copy(cantidadTexto = texto)
        limpiarErrorCantidad()
    }
    fun cambiarTipo(tipo: TipoMovimiento) {
        if (_guardando.value) return
        _formulario.value = _formulario.value.copy(tipo = tipo, idReposicion = null)
        limpiarError()
    }
    fun cambiarObservaciones(texto: String) {
        if (!_guardando.value) _formulario.value = _formulario.value.copy(observaciones = texto)
    }
    fun elegirReposicion(id: Long?) {
        if (!_guardando.value && _formulario.value.tipo == TipoMovimiento.CARGA)
            _formulario.value = _formulario.value.copy(idReposicion = id)
    }
    fun prepararConfirmacion(): Boolean {
        limpiarError()
        if (!validarCantidad(_formulario.value.cantidadTexto) || _formulario.value.errorObservaciones != null) return false
        return validarRecepcion(convertirCantidad(_formulario.value.cantidadTexto) ?: return false)
    }
    fun guardarFormulario() {
        val datos = _formulario.value
        registrarDesdeFormulario(datos.idSilo, datos.tipo, datos.cantidadTexto, datos.idUsuario)
    }

    private val _guardando = MutableStateFlow(false)
    val guardando = _guardando.asStateFlow()
    private val _resultado = MutableStateFlow<Boolean?>(null)
    val resultado = _resultado.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _errorCantidad = MutableStateFlow<String?>(null)
    val errorCantidad = _errorCantidad.asStateFlow()
    val errores: StateFlow<MovimientoErrores> = combine(_errorCantidad, _error) { cantidad, general ->
        MovimientoErrores(cantidad, general)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MovimientoErrores())

    private val _idSilo = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val silo: StateFlow<Silo?> = _idSilo.flatMapLatest { id ->
        if (id != null) siloRepository.obtenerSiloPorId(id) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val reposiciones: StateFlow<List<SeguimientoSilo>> = _idSilo.flatMapLatest { id ->
        if (id == null) flowOf(emptyList<SeguimientoSilo>()) else seguimientoRepository.obtener(id)
    }.map { lista -> lista.filter { it.tipo == "REPOSICION" && it.estado == "PROGRAMADA" && (it.cantidadPendiente() ?: 0.0) > 0 } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nombreGranja: StateFlow<String> = combine(silo, granjaRepository.obtenerGranjas()) { silo, granjas ->
        silo?.let { datos -> granjas.firstOrNull { it.id == datos.idGranja }?.nombre ?: "Granja #${datos.idGranja}" } ?: ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    private var refrescoReposiciones: Job? = null
    private var versionContexto = 0L

    fun cargarContexto(idSilo: Long) {
        val seleccionado = idSilo.takeIf { it > 0L }
        if (_idSilo.value == seleccionado) return
        versionContexto++
        _idSilo.value = seleccionado
        refrescoReposiciones?.cancel()
        _error.value = null
        if (seleccionado != null && !_guardando.value) actualizarReposiciones()
        else _actualizandoReposiciones.value = false
    }

    private val _actualizandoReposiciones = MutableStateFlow(false)
    val actualizandoReposiciones = _actualizandoReposiciones.asStateFlow()
    fun actualizarReposiciones() {
        val id = _idSilo.value ?: return
        if (_guardando.value || refrescoReposiciones?.isActive == true) return
        val version = versionContexto
        _actualizandoReposiciones.value = true
        refrescoReposiciones = viewModelScope.launch {
            try {
                val r = seguimientoRepository.sincronizar(id)
                if (versionContexto == version) _error.value = if (r.isFailure)
                    "No se pudieron actualizar las reposiciones. Comprueba la conexión y vuelve a intentar." else null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (versionContexto == version) _error.value = "No se pudieron actualizar las reposiciones. Comprueba la conexión y vuelve a intentar."
            } finally {
                if (versionContexto == version) _actualizandoReposiciones.value = false
            }
        }
    }

    private fun convertirCantidad(texto: String): Double? =
        texto.trim().replace(',', '.').toDoubleOrNull()

    fun validarCantidad(cantidadTexto: String): Boolean {
        val cantidad = convertirCantidad(cantidadTexto)
        _errorCantidad.value = when {
            cantidadTexto.isBlank() -> "Ingresa la cantidad."
            cantidad == null || !cantidad.isFinite() -> "Ingresa un número válido. Ejemplo: 100,5."
            cantidad <= 0 -> "La cantidad debe ser mayor a cero."
            else -> null
        }
        return _errorCantidad.value == null
    }

    private fun validarRecepcion(cantidad: Double): Boolean {
        val datos = _formulario.value
        val id = datos.idReposicion ?: return true
        val reposicion = reposiciones.value.firstOrNull { it.id == id && it.idSilo == datos.idSilo }
        val pendiente = reposicion?.cantidadPendiente()
        if (datos.tipo != TipoMovimiento.CARGA || pendiente == null || pendiente <= 0) {
            _error.value = "Esta reposición ya no está disponible para recibir alimento. Actualiza la lista."; return false
        }
        if (java.math.BigDecimal.valueOf(cantidad).compareTo(java.math.BigDecimal.valueOf(pendiente)) > 0) {
            _errorCantidad.value = "La cantidad supera los kilos pendientes de esta reposición."; return false
        }
        return true
    }

    fun registrarMovimiento(idSilo: Long, tipo: TipoMovimiento, cantidad: Double, idUsuario: Long) {
        if (_guardando.value) return
        limpiarError()
        _resultado.value = null
        if (!cantidad.isFinite() || cantidad <= 0) {
            _errorCantidad.value = "La cantidad debe ser un número válido mayor a cero."
            return
        }
        if (idSilo <= 0L || idUsuario <= 0L) {
            _error.value = "No se pudo identificar el silo o el usuario."
            return
        }
        val extras = _formulario.value
        if (extras.errorObservaciones != null) return
        if (extras.idReposicion != null && !validarRecepcion(cantidad)) return
        val version = versionContexto
        _guardando.value = true
        viewModelScope.launch {
            try {
                val request = NuevoMovimientoRequest(
                    idSilo = idSilo, tipoMovimiento = tipo.name,
                    cantidad = cantidad, idUsuario = idUsuario,
                    observaciones = extras.observaciones,
                    idReposicion = extras.idReposicion.takeIf { tipo == TipoMovimiento.CARGA && extras.idSilo == idSilo }
                )
                val respuesta = movimientoRepository.registrarMovimiento(request)
                if (respuesta.isFailure) {
                    if (versionContexto == version) {
                        _error.value = respuesta.exceptionOrNull()?.message ?: "No se pudo guardar el movimiento."
                    }
                    return@launch
                }
                // El servidor confirmó el guardado. No se pide repetirlo si falla el refresco.
                try {
                    movimientoRepository.sincronizarMovimientos(idSilo)
                    seguimientoRepository.sincronizar(idSilo)
                    val siloLocal = siloRepository.obtenerSiloPorId(idSilo).first()
                    if (siloLocal != null) siloRepository.sincronizarSilosPorGranja(siloLocal.idGranja)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // El movimiento permanece guardado en el servidor.
                }
                if (versionContexto == version) _resultado.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (versionContexto == version) {
                    _error.value = "No se pudo completar la solicitud. Revisa el historial antes de intentar nuevamente."
                }
            } finally {
                _guardando.value = false
                // El guardado refresca el silo original. Atiende también la selección que quedó pendiente.
                if (isActive && versionContexto != version) actualizarReposiciones()
            }
        }
    }

    fun registrarDesdeFormulario(idSilo: Long, tipo: TipoMovimiento, cantidadTexto: String, idUsuario: Long) {
        if (_guardando.value) return
        _error.value = null
        if (!validarCantidad(cantidadTexto)) return
        val cantidad = convertirCantidad(cantidadTexto) ?: return
        registrarMovimiento(idSilo, tipo, cantidad, idUsuario)
    }
    fun limpiarErrorCantidad() { _errorCantidad.value = null; _error.value = null }
    fun limpiarError() { _error.value = null; _errorCantidad.value = null }
    fun resetearResultado() { _resultado.value = null }
}

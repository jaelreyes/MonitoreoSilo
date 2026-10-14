package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MovimientoFormularioUiState(
    val idSilo: Long = 0,
    val idUsuario: Long = 0,
    val tipo: TipoMovimiento = TipoMovimiento.CARGA,
    val cantidadTexto: String = ""
)

data class MovimientoErrores(val cantidad: String? = null, val general: String? = null)

class MovimientoViewModel(
    private val movimientoRepository: MovimientoRepository,
    private val siloRepository: SiloRepository,
    private val granjaRepository: GranjaRepository
) : ViewModel() {
    private val _formulario = MutableStateFlow(MovimientoFormularioUiState())
    val formulario = _formulario.asStateFlow()

    fun iniciarFormulario(idSilo: Long, idUsuario: Long) {
        if (_formulario.value.idSilo != idSilo || _formulario.value.idUsuario != idUsuario) {
            _formulario.value = MovimientoFormularioUiState(idSilo, idUsuario)
            limpiarError()
            resetearResultado()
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
        _formulario.value = _formulario.value.copy(tipo = tipo)
        limpiarError()
    }
    fun prepararConfirmacion(): Boolean {
        limpiarError()
        return validarCantidad(_formulario.value.cantidadTexto)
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

    val nombreGranja: StateFlow<String> = combine(silo, granjaRepository.obtenerGranjas()) { silo, granjas ->
        silo?.let { datos -> granjas.firstOrNull { it.id == datos.idGranja }?.nombre ?: "Granja #${datos.idGranja}" } ?: ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun cargarContexto(idSilo: Long) {
        _idSilo.value = idSilo.takeIf { it > 0L }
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
        _guardando.value = true
        viewModelScope.launch {
            try {
                val request = NuevoMovimientoRequest(
                    idSilo = idSilo, tipoMovimiento = tipo.name,
                    cantidad = cantidad, idUsuario = idUsuario
                )
                val respuesta = movimientoRepository.registrarMovimiento(request)
                if (respuesta.isFailure) {
                    _error.value = respuesta.exceptionOrNull()?.message ?: "No se pudo guardar el movimiento."
                    return@launch
                }
                // El servidor confirmó el guardado. No se pide repetirlo si falla el refresco.
                try {
                    movimientoRepository.sincronizarMovimientos(idSilo)
                    val siloLocal = siloRepository.obtenerSiloPorId(idSilo).first()
                    if (siloLocal != null) siloRepository.sincronizarSilosPorGranja(siloLocal.idGranja)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // El movimiento permanece guardado en el servidor.
                }
                _resultado.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = "No se pudo completar la solicitud. Revisa el historial antes de intentar nuevamente."
            } finally {
                _guardando.value = false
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

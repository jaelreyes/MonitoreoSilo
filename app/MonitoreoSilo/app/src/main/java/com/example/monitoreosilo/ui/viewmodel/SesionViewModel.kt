package com.example.monitoreosilo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.IOException
import java.util.Locale

class SesionViewModel(
    private val usuarioDao: UsuarioDao,
    private val apiService: SiloApiService,
    context: Context
) : ViewModel() {
    private val preferencias = context.applicationContext.getSharedPreferences(
        "sesion_usuario", Context.MODE_PRIVATE
    )
    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual = _usuarioActual.asStateFlow()
    private val _restaurandoSesion = MutableStateFlow(true)
    val restaurandoSesion = _restaurandoSesion.asStateFlow()
    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()
    private val _errorLogin = MutableStateFlow<String?>(null)
    val errorLogin = _errorLogin.asStateFlow()
    private val _errorRut = MutableStateFlow<String?>(null)
    val errorRut = _errorRut.asStateFlow()
    private val _errorPassword = MutableStateFlow<String?>(null)
    val errorPassword = _errorPassword.asStateFlow()
    val sesionVencida = CredencialApi.sesionVencida

    private var loginJob: Job? = null

    init {
        CredencialApi.inicializar(context)
        viewModelScope.launch {
            try {
                val id = preferencias.getLong("id_usuario", -1L)
                if (id > 0L) {
                    if (!CredencialApi.comprobarVigencia()) {
                        finalizarSesionVencida()
                        return@launch
                    }
                    val usuario = usuarioDao.obtenerUsuarioPorId(id).first()
                    if (usuario != null) _usuarioActual.value = usuario
                    else CredencialApi.borrar()
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                _errorLogin.value = "No se pudo recuperar la sesión. Inicia sesión nuevamente."
            } finally { _restaurandoSesion.value = false }
        }
        viewModelScope.launch {
            CredencialApi.sesionVencida.collect { vencida ->
                if (vencida) finalizarSesionVencida()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                if (_usuarioActual.value != null) CredencialApi.comprobarVigencia()
            }
        }
    }

    private fun finalizarSesionVencida() {
        cerrarSesion()
        _errorLogin.value = "Tu sesión venció. Inicia sesión nuevamente."
    }

    fun iniciarSesion(rut: String, password: String) {
        if (_cargando.value || _restaurandoSesion.value) return
        limpiarErrores()
        val normalizado = rut.trim().replace(".", "").uppercase(Locale.ROOT)
        if (normalizado.isBlank()) _errorRut.value = "Ingresa tu RUT"
        else if (!Regex("^[0-9]{7,8}-[0-9K]$").matches(normalizado))
            _errorRut.value = "Usa el formato 12345678-9"
        if (password.isBlank()) _errorPassword.value = "Ingresa tu contraseña"
        if (_errorRut.value != null || _errorPassword.value != null) {
            _errorLogin.value = "Revisa los campos indicados"; return
        }
        _cargando.value = true
        loginJob = viewModelScope.launch {
            var tokenNuevo: String? = null
            var guardado = false
            try {
                val inicioSolicitud = System.currentTimeMillis()
                val response = apiService.login(LoginRequest(normalizado, password))
                if (!response.isSuccessful) {
                    _errorLogin.value = if (response.code() == 401) "RUT o contraseña incorrectos"
                    else "No se pudo iniciar sesión (${response.code()})"
                    return@launch
                }
                val dto = response.body() ?: error("El servidor no devolvió el usuario")
                tokenNuevo = dto.token?.takeIf { it.isNotBlank() }
                    ?: error("El backend no entregó una credencial. Actualiza el backend.")
                val usuario = Usuario(dto.id, dto.rut, dto.nombre,
                    RolUsuario.valueOf(dto.rol), dto.idGranja)
                require(usuario.id > 0L)
                usuarioDao.insertarUsuarios(listOf(usuario))
                coroutineContext.ensureActive()
                // Guardado y publicación de usuario en el hilo principal:
                // cerrarSesion no se intercala entre estas dos operaciones.
                check(CredencialApi.guardar(usuario.id, checkNotNull(tokenNuevo), inicioSolicitud))
                guardado = true
                _usuarioActual.value = usuario
            } catch (e: CancellationException) { throw e }
            catch (e: IOException) {
                _errorLogin.value = "No se pudo contactar al servidor. Revisa tu conexión."
            } catch (e: Exception) {
                _errorLogin.value = "No se pudo completar el inicio de sesión."
            } finally {
                if (!guardado) tokenNuevo?.let { token ->
                    viewModelScope.launch {
                        try { apiService.logout("Bearer $token") }
                        catch (e: CancellationException) { throw e }
                        catch (e: Exception) { /* La credencial vence en el servidor. */ }
                    }
                }
                _cargando.value = false
            }
        }
    }
    fun limpiarErrorRut() { _errorRut.value = null; _errorLogin.value = null }
    fun limpiarErrorPassword() { _errorPassword.value = null; _errorLogin.value = null }
    fun limpiarErrores() {
        _errorRut.value = null; _errorPassword.value = null; _errorLogin.value = null
    }
    suspend fun actualizarPerfil(perfil: PerfilDto) {
        val usuario = _usuarioActual.value ?: return
        if (usuario.id != perfil.id) return
        if (perfil.rol != usuario.rol || perfil.idGranja != usuario.idGranja || perfil.estado != EstadoCuenta.ACTIVA) {
            finalizarSesionVencida()
            return
        }
        val actualizado = usuario.copy(nombre = perfil.nombre)
        usuarioDao.insertarUsuarios(listOf(actualizado))
        _usuarioActual.compareAndSet(usuario, actualizado)
    }

    fun claveModificada() {
        cerrarSesion()
        _errorLogin.value = "Contraseña actualizada. Inicia sesión nuevamente."
    }

    fun cerrarSesion() {
        loginJob?.cancel(); loginJob = null
        val token = CredencialApi.token()
        CredencialApi.borrar()
        _usuarioActual.value = null
        _cargando.value = false
        limpiarErrores()
        if (token != null) viewModelScope.launch {
            try { apiService.logout("Bearer $token") }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { /* Cierre local completo aunque no haya red. */ }
        }
    }
}

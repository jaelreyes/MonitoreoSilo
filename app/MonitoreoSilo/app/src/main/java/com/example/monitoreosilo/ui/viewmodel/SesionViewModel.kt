package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.LoginRequest
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

class SesionViewModel(
    private val usuarioDao: UsuarioDao,
    private val apiService: SiloApiService
) : ViewModel() {

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual = _usuarioActual.asStateFlow()

    private val _cargando = MutableStateFlow(false)
    val cargando = _cargando.asStateFlow()

    private val _errorLogin = MutableStateFlow<String?>(null)
    val errorLogin = _errorLogin.asStateFlow()

    private val _errorRut = MutableStateFlow<String?>(null)
    val errorRut = _errorRut.asStateFlow()

    private val _errorPassword = MutableStateFlow<String?>(null)
    val errorPassword = _errorPassword.asStateFlow()

    fun iniciarSesion(rut: String, password: String) {
        if (_cargando.value) return

        limpiarErrores()

        val rutNormalizado = rut
            .trim()
            .replace(".", "")
            .uppercase(Locale.ROOT)

        if (rutNormalizado.isBlank()) {
            _errorRut.value = "Ingresa tu RUT"
        } else if (
            !Regex("^\\d{7,8}-[0-9K]$").matches(rutNormalizado)
        ) {
            _errorRut.value = "Usa el formato 12345678-9"
        }

        if (password.isBlank()) {
            _errorPassword.value = "Ingresa tu contraseña"
        }

        if (_errorRut.value != null || _errorPassword.value != null) {
            _errorLogin.value = "Revisa los campos indicados"
            return
        }

        _cargando.value = true

        viewModelScope.launch {
            try {
                val response = apiService.login(
                    LoginRequest(rutNormalizado, password)
                )

                if (!response.isSuccessful) {
                    _errorLogin.value = if (response.code() == 401) {
                        "RUT o contraseña incorrectos"
                    } else {
                        "No se pudo iniciar sesión (${response.code()})"
                    }

                    return@launch
                }

                val dto = response.body()

                if (dto == null) {
                    _errorLogin.value = "El servidor no devolvió el usuario"
                    return@launch
                }

                val usuario = Usuario(
                    id = dto.id,
                    rut = dto.rut,
                    nombre = dto.nombre,
                    rol = RolUsuario.valueOf(dto.rol),
                    idGranja = dto.idGranja
                )

                // Guardar los datos del usuario, sin su contraseña.
                usuarioDao.insertarUsuarios(listOf(usuario))

                _usuarioActual.value = usuario

            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                _errorLogin.value =
                    "No se pudo contactar al servidor. Revisa tu conexión."
            } catch (e: Exception) {
                _errorLogin.value =
                    "No se pudo completar el inicio de sesión."
            } finally {
                _cargando.value = false
            }
        }
    }

    fun limpiarErrores() {
        _errorLogin.value = null
        _errorRut.value = null
        _errorPassword.value = null
    }

    fun cerrarSesion() {
        _usuarioActual.value = null
        limpiarErrores()
    }
}
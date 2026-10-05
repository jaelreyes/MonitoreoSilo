package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.LoginRequest
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SesionViewModel(
    private val usuarioDao: UsuarioDao,
    private val apiService: SiloApiService
) : ViewModel() {

    private val _usuarioActual = MutableStateFlow<Usuario?>(null)
    val usuarioActual = _usuarioActual.asStateFlow()

    private val _errorLogin = MutableStateFlow<String?>(null)
    val errorLogin = _errorLogin.asStateFlow()

    fun iniciarSesion(rut: String, password: String) {
        viewModelScope.launch {
            try {
                val response = apiService.login(LoginRequest(rut.trim(), password))

                if (response.isSuccessful) {
                    val dto = response.body()
                    if (dto != null) {
                        _usuarioActual.value = Usuario(
                            id = dto.id,
                            rut = dto.rut,
                            nombre = dto.nombre,
                            rol = com.example.monitoreosilo.model.RolUsuario.valueOf(dto.rol),
                            idGranja = dto.idGranja
                        )
                        _errorLogin.value = null
                    }
                } else {
                    // El backend ya nos dice exactamente qué pasó (401: rut no existe o password incorrecta)
                    _errorLogin.value = "RUT o contraseña incorrectos"
                }
            } catch (e: Exception) {
                _errorLogin.value = "Sin conexión al servidor"
            }
        }
    }

    fun cerrarSesion() {
        _usuarioActual.value = null
    }
}
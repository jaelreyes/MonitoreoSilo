package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.Usuario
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

    fun iniciarSesion(rut: String) {
        viewModelScope.launch {
            try {
                val response = apiService.obtenerUsuarios()
                if (response.isSuccessful) {
                    val usuarios = response.body() ?: emptyList()
                    val rutLimpio = rut.trim()
                    val encontrado = usuarios.find { it.rut.trim().equals(rutLimpio, ignoreCase = true) }

                    if (encontrado != null) {
                        _usuarioActual.value = Usuario(
                            id = encontrado.id,
                            rut = encontrado.rut,
                            nombre = encontrado.nombre,
                            rol = com.example.monitoreosilo.model.RolUsuario.valueOf(encontrado.rol),
                            idGranja = encontrado.idGranja
                        )
                        _errorLogin.value = null
                    } else {
                        _errorLogin.value = "RUT no encontrado"
                    }
                } else {
                    _errorLogin.value = "No se pudo conectar al servidor"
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
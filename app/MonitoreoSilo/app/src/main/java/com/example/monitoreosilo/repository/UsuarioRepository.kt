package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.Flow

class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val apiService: SiloApiService
) {

    fun obtenerUsuarios(): Flow<List<Usuario>> {
        return usuarioDao.obtenerUsuarios()
    }

    suspend fun sincronizarUsuarios() {
        try {
            val response = apiService.obtenerUsuarios()
            if (response.isSuccessful) {
                val usuarios = response.body()?.map { dto ->
                    Usuario(
                        id = dto.id,
                        rut = dto.rut,
                        nombre = dto.nombre,
                        rol = RolUsuario.valueOf(dto.rol),
                        idGranja = dto.idGranja
                    )
                } ?: emptyList()
                usuarioDao.insertarUsuarios(usuarios)
            }
        } catch (e: Exception) {
            // sin conexión: se mantiene lo que ya hay en Room
        }
    }
}

package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException

class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val apiService: SiloApiService
) {

    fun obtenerUsuarios(): Flow<List<Usuario>> {
        return usuarioDao.obtenerUsuarios()
    }

    suspend fun sincronizarUsuarios(): Result<Unit> {
        return try {
            val response = apiService.obtenerUsuarios()

            if (!response.isSuccessful) {
                return Result.failure(
                    IllegalStateException(
                        "No se pudieron actualizar los usuarios " +
                                "(${response.code()})"
                    )
                )
            }

            val datos = response.body()
                ?: return Result.failure(
                    IllegalStateException(
                        "El servidor no devolvió los usuarios"
                    )
                )

            val usuarios = datos.map { dto ->
                Usuario(
                    id = dto.id,
                    rut = dto.rut,
                    nombre = dto.nombre,
                    rol = RolUsuario.valueOf(dto.rol),
                    idGranja = dto.idGranja
                )
            }

            usuarioDao.insertarUsuarios(usuarios)

            Result.success(Unit)

        } catch (e: CancellationException) {
            throw e

        } catch (e: IOException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo contactar al servidor. " +
                            "Puedes consultar los usuarios guardados.",
                    e
                )
            )

        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "No se pudieron procesar o guardar los datos de los usuarios.",
                    e
                )
            )
        }
    }
}

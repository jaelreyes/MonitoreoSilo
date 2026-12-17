package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.SiloDao
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.time.LocalDateTime

class SiloRepository(
    private val siloDao: SiloDao,
    private val apiService: SiloApiService
) {

    fun obtenerSiloPorId(
        siloId: Long
    ): Flow<Silo?> {
        return siloDao.obtenerSiloPorId(siloId)
    }

    fun obtenerSilosPorGranja(
        idGranja: Long
    ): Flow<List<Silo>> {
        return siloDao.obtenerSilosPorGranja(idGranja)
    }

    fun obtenerSilosCriticos(): Flow<List<Silo>> {
        return siloDao.obtenerSilosCriticos()
    }

    suspend fun sincronizarSilosPorGranja(
        idGranja: Long
    ): Result<Unit> {
        return try {
            val response =
                apiService.obtenerSilosPorGranja(idGranja)

            if (!response.isSuccessful) {
                return Result.failure(
                    IllegalStateException(
                        "No se pudieron actualizar los silos " +
                                "(${response.code()}). " +
                                "Se mantienen los datos guardados."
                    )
                )
            }

            val datos = response.body()
                ?: return Result.failure(
                    IllegalStateException(
                        "El servidor no devolvió los silos."
                    )
                )

            val silos = datos.map { dto ->
                require(
                    dto.capacidadTotal.isFinite() &&
                            dto.capacidadTotal > 0 &&
                            dto.nivelActual.isFinite() &&
                            dto.nivelActual >= 0 &&
                            dto.nivelActual <= dto.capacidadTotal
                ) {
                    "El servidor devolvió un nivel o capacidad inválidos."
                }

                Silo(
                    id = dto.id,
                    idGranja = dto.idGranja,
                    codigo = dto.codigo,
                    capacidadTotal = dto.capacidadTotal,
                    nivelActual = dto.nivelActual,
                    estadoSilo = EstadoSilo.valueOf(dto.estadoSilo),
                    fechaActualizacion =
                        LocalDateTime.parse(dto.fechaActualizacion),
                    tipoAlimento = dto.tipoAlimento
                )
            }

            if (response.code() != 200) return Result.failure(
                IllegalStateException("El listado de silos está incompleto. Se mantienen los datos guardados.")
            )
            siloDao.reconciliar(idGranja, silos)

            Result.success(Unit)

        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo contactar al servidor. " +
                            "Se muestran los datos guardados en el teléfono.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "No se pudieron procesar los datos de los silos. " +
                            "Se mantienen los datos guardados.",
                    e
                )
            )
        }
    }


    // El POST/PUT ya fue confirmado. Un fallo de lectura posterior no debe provocar otra escritura.
    private suspend fun trasEscritura(granja: Long): Result<Unit> {
        sincronizarSilosPorGranja(granja)
        return Result.success(Unit)
    }

    private fun falloEscritura(e: Exception): Result<Unit> = Result.failure(
        IllegalStateException(if (e is IOException) "No se pudo conectar con el servidor."
            else "No se pudo confirmar la operación. Actualiza la lista antes de reintentar.", e)
    )

    // Crear un silo (JEFATURA)
    suspend fun crearSilo(
        datos: com.example.monitoreosilo.network.NuevoSiloRequest
    ): Result<Unit> {
        return try {
            val response = apiService.crearSilo(datos)

            if (response.isSuccessful) {
                trasEscritura(datos.idGranja)
            } else {
                Result.failure(
                    IllegalStateException(
                        "No se pudo crear el silo (${response.code()})."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            falloEscritura(e)
        }
    }

    // Editar un silo (JEFATURA)
    suspend fun actualizarSilo(
        id: Long,
        idGranja: Long,
        datos: com.example.monitoreosilo.network.ActualizarSiloRequest
    ): Result<Unit> {
        return try {
            val response = apiService.actualizarSilo(id, datos)

            if (response.isSuccessful) {
                trasEscritura(idGranja)
            } else {
                Result.failure(
                    IllegalStateException(
                        "No se pudo actualizar el silo (${response.code()})."
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            falloEscritura(e)
        }
    }



    // Eliminar silo del backend y de Room (JEFATURA)
    suspend fun eliminarSilo(
        id: Long
    ): Result<Unit> {
        return try {
            val response = apiService.eliminarSilo(id)

            if (response.isSuccessful) {

                // El servidor confirmó la eliminación.
                // Ahora quitamos el silo de la base local.
                siloDao.eliminarSiloPorId(id)

                Result.success(Unit)

            } else {
                val mensaje = when (response.code()) {
                    401 -> "Tu sesión no es válida. Inicia sesión nuevamente."
                    403 -> "No tienes permisos para eliminar silos."
                    404 -> "El silo ya no existe en el servidor."
                    409 -> "No se puede eliminar el silo porque tiene registros relacionados."
                    else -> "No se pudo eliminar el silo (${response.code()})."
                }

                Result.failure(
                    IllegalStateException(mensaje)
                )
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo conectar con el servidor.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "No se pudo confirmar la eliminación. Actualiza la lista.",
                    e
                )
            )
        }
    }


}

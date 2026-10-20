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

            siloDao.insertarSilos(silos)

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
}
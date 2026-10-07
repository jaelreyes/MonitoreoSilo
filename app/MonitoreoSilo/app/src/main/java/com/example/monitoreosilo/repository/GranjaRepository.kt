package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.GranjaDao
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException

class GranjaRepository(
    private val granjaDao: GranjaDao,
    private val apiService: SiloApiService
) {

    fun obtenerGranjas(): Flow<List<Granja>> {
        return granjaDao.obtenerGranjas()
    }

    suspend fun sincronizarGranjas(): Result<Unit> {
        return try {
            val response = apiService.obtenerGranjas()

            if (!response.isSuccessful) {
                return Result.failure(
                    IllegalStateException(
                        "No se pudieron actualizar las granjas " +
                                "(${response.code()})"
                    )
                )
            }

            val datos = response.body()
                ?: return Result.failure(
                    IllegalStateException(
                        "El servidor no devolvió las granjas"
                    )
                )

            val granjas = datos.map { dto ->
                Granja(
                    id = dto.id,
                    nombre = dto.nombre,
                    ubicacion = dto.ubicacion
                )
            }

            granjaDao.insertarGranjas(granjas)

            Result.success(Unit)

        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo contactar al servidor. " +
                            "Puedes consultar las granjas guardadas.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "No se pudieron guardar los datos de las granjas.",
                    e
                )
            )
        }
    }
}
package com.example.monitoreosilo.repository

import android.util.Log
import com.example.monitoreosilo.data.MovimientoDao
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.MovimientoDto
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDateTime

class MovimientoRepository(
    private val movimientoDao: MovimientoDao,
    private val apiService: SiloApiService
) {

    fun obtenerMovimientosPorSilo(
        idSilo: Long
    ): Flow<List<Movimiento>> {
        return movimientoDao.obtenerMovimientosPorSilo(idSilo)
    }

    fun obtenerMovimientosPorGranja(
        idGranja: Long
    ): Flow<List<Movimiento>> {
        return movimientoDao.obtenerMovimientosPorGranja(idGranja)
    }

    suspend fun registrarMovimiento(
        request: NuevoMovimientoRequest
    ): Result<Unit> {
        return ejecutar {
            val response = apiService.registrarMovimiento(request)

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    mensajeServidor(
                        cuerpo = response.errorBody()?.string(),
                        defecto = "No se pudo guardar el movimiento " +
                                "(${response.code()})"
                    )
                )
            }
        }
    }

    suspend fun sincronizarMovimientos(
        idSilo: Long
    ): Result<Unit> {
        return ejecutar {
            val response =
                apiService.obtenerMovimientosPorSilo(idSilo)

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    mensajeServidor(
                        cuerpo = response.errorBody()?.string(),
                        defecto = "No se pudo actualizar el historial " +
                                "(${response.code()})"
                    )
                )
            }

            val datos = response.body()
                ?: throw IllegalStateException(
                    "El servidor no devolvió los movimientos"
                )

            val movimientos = datos.map { dto ->
                dto.aEntidad()
            }

            movimientoDao.insertarMovimientos(movimientos)
        }
    }

    private fun MovimientoDto.aEntidad(): Movimiento {
        require(
            nivelAnterior == null ||
                    (nivelAnterior.isFinite() && nivelAnterior >= 0)
        ) {
            "El servidor devolvió un nivel anterior inválido."
        }

        require(
            nivelPosterior == null ||
                    (nivelPosterior.isFinite() && nivelPosterior >= 0)
        ) {
            "El servidor devolvió un nivel posterior inválido."
        }

        return Movimiento(
            id = id,
            idSilo = idSilo,
            tipoMovimiento = TipoMovimiento.valueOf(tipoMovimiento),
            cantidad = cantidad,
            fecha = LocalDateTime.parse(fecha),
            idUsuario = idUsuario,
            nivelAnterior = nivelAnterior,
            nivelPosterior = nivelPosterior,
            observaciones = observaciones,
            idReposicion = idReposicion
        )
    }

    private fun mensajeServidor(
        cuerpo: String?,
        defecto: String
    ): String {
        return runCatching {
            JSONObject(cuerpo ?: "{}")
                .optString("message")
                .takeIf { it.isNotBlank() }
        }.getOrNull() ?: defecto
    }

    private suspend fun ejecutar(
        accion: suspend () -> Unit
    ): Result<Unit> {
        return try {
            accion()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(
                IllegalStateException(
                    "No se pudo contactar al servidor. Revisa tu conexión.",
                    e
                )
            )
        } catch (e: Exception) {
            Log.e(
                "HistorialMovimientos",
                "Falló la operación de movimientos",
                e
            )
            Result.failure(e)
        }
    }
}
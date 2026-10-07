package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.AlertaDao
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.network.AlertaDto
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import java.io.IOException
import java.time.LocalDateTime

class AlertaRepository(
    private val alertaDao: AlertaDao,
    private val apiService: SiloApiService
) {

    fun obtenerAlertasPorGranja(
        idGranja: Long
    ): Flow<List<Alerta>> {
        return alertaDao.obtenerAlertasPorGranja(idGranja)
    }

    fun obtenerAlertasNoLeidas(): Flow<List<Alerta>> {
        return alertaDao.obtenerAlertasNoLeidas()
    }

    suspend fun sincronizarAlertas(): Result<Unit> {
        return ejecutar {
            val response = apiService.obtenerAlertas()

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    "No se pudieron actualizar las alertas " +
                            "(${response.code()})"
                )
            }

            val datos = response.body()
                ?: throw IllegalStateException(
                    "El servidor no devolvió las alertas"
                )

            val alertas = datos.map { dto ->
                dto.aEntidad()
            }

            alertaDao.insertarAlertas(alertas)
        }
    }

    suspend fun marcarLeida(
        idAlerta: Long
    ): Result<Unit> {
        return ejecutar {
            val response = apiService.marcarAlertaLeida(idAlerta)

            if (!response.isSuccessful) {
                throw IllegalStateException(
                    "No se pudo marcar la alerta como leída " +
                            "(${response.code()})"
                )
            }

            val dto = response.body()
                ?: throw IllegalStateException(
                    "El servidor no devolvió la alerta actualizada"
                )

            alertaDao.insertarAlerta(dto.aEntidad())
        }
    }

    private fun AlertaDto.aEntidad(): Alerta {
        return Alerta(
            id = id,
            idSilo = idSilo,
            tipo = EstadoSilo.valueOf(tipo),
            mensaje = mensaje,
            fecha = LocalDateTime.parse(fecha),
            leida = leida
        )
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
                    "No se pudo contactar al servidor. " +
                            "Puedes consultar las alertas guardadas.",
                    e
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
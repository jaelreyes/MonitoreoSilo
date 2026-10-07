package com.example.monitoreosilo.notificaciones

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlin.coroutines.coroutineContext

class AlertasWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val idGranja = inputData.getLong("id_granja", -1L)
        val token = inputData.getString("token")
            ?: return Result.failure()

        if (idGranja <= 0L) {
            return Result.failure()
        }

        val preferencias = applicationContext.getSharedPreferences(
            "revision_alertas",
            Context.MODE_PRIVATE
        )

        // El programador guardará esta configuración al iniciar sesión
        // o cambiar de granja, y la borrará al cerrar sesión.
        fun sigueVigente(): Boolean {
            return preferencias.getString("token", null) == token &&
                    preferencias.getLong("id_granja", -1L) == idGranja
        }

        if (!sigueVigente()) {
            return Result.success()
        }

        val gestor = GestorNotificaciones(applicationContext)

        if (!gestor.estanHabilitadas()) {
            return Result.success()
        }

        return try {
            val database = AppDatabase.getInstance(applicationContext)
            val apiService = RetrofitClient.apiService

            val siloRepository = SiloRepository(
                database.siloDao(),
                apiService
            )

            val alertaRepository = AlertaRepository(
                database.alertaDao(),
                apiService
            )

            val resultadoSilos =
                siloRepository.sincronizarSilosPorGranja(idGranja)

            if (!sigueVigente()) {
                return Result.success()
            }

            if (resultadoSilos.isFailure) {
                return Result.retry()
            }

            val resultadoAlertas =
                alertaRepository.sincronizarAlertas()

            if (!sigueVigente()) {
                return Result.success()
            }

            if (resultadoAlertas.isFailure) {
                return Result.retry()
            }

            val silosPorId = siloRepository
                .obtenerSilosPorGranja(idGranja)
                .first()
                .associateBy { it.id }

            val alertas = alertaRepository
                .obtenerAlertasPorGranja(idGranja)
                .first()

            // Consideramos la alerta más reciente de cada silo.
            // Si ya fue leída, no recuperamos avisos anteriores.
            val ultimasAlertas = alertas
                .groupBy { it.idSilo }
                .values
                .mapNotNull { grupo ->
                    grupo.maxWithOrNull(
                        compareBy({ it.fecha }, { it.id })
                    )
                }

            for (alerta in ultimasAlertas) {
                coroutineContext.ensureActive()

                if (!sigueVigente()) {
                    return Result.success()
                }

                val silo = silosPorId[alerta.idSilo] ?: continue

                // Evitamos avisar sobre un nivel que ya se recuperó.
                if (
                    !alerta.leida &&
                    alerta.tipo != EstadoSilo.NORMAL &&
                    silo.estadoSilo == alerta.tipo
                ) {
                    gestor.publicar(
                        alerta = alerta,
                        idGranja = idGranja
                    )
                }
            }

            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
package com.example.monitoreosilo.notificaciones

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.UUID
import java.util.concurrent.TimeUnit

class ProgramadorAlertas(context: Context) {

    private val appContext = context.applicationContext

    private val workManager = WorkManager.getInstance(appContext)

    private val preferencias = appContext.getSharedPreferences(
        "revision_alertas",
        Context.MODE_PRIVATE
    )

    private val restricciones = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun programar(idUsuario: Long, idGranja: Long) {
        if (idUsuario <= 0L || idGranja <= 0L) {
            cancelar()
            return
        }

        val tokenAnterior = preferencias.getString("token", null)

        val mismaConfiguracion =
            preferencias.getLong("id_usuario", -1L) == idUsuario &&
                    preferencias.getLong("id_granja", -1L) == idGranja &&
                    tokenAnterior != null

        val token = if (mismaConfiguracion) {
            requireNotNull(tokenAnterior)
        } else {
            UUID.randomUUID().toString()
        }

        val guardado = preferencias.edit()
            .putLong("id_usuario", idUsuario)
            .putLong("id_granja", idGranja)
            .putString("token", token)
            .commit()

        if (!guardado) {
            cancelar()
            return
        }

        val datos = workDataOf(
            "id_granja" to idGranja,
            "token" to token
        )

        val trabajoPeriodico =
            PeriodicWorkRequestBuilder<AlertasWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(restricciones)
                .setInputData(datos)
                .build()

        workManager.enqueueUniquePeriodicWork(
            TRABAJO_PERIODICO,
            ExistingPeriodicWorkPolicy.UPDATE,
            trabajoPeriodico
        )

        if (!mismaConfiguracion) {
            revisarAhora()
        }
    }

    fun revisarAhora() {
        val token = preferencias.getString("token", null)
            ?: return

        val idGranja = preferencias.getLong("id_granja", -1L)

        if (idGranja <= 0L) return

        val trabajo = OneTimeWorkRequestBuilder<AlertasWorker>()
            .setConstraints(restricciones)
            .setInputData(
                workDataOf(
                    "id_granja" to idGranja,
                    "token" to token
                )
            )
            .build()

        workManager.enqueueUniqueWork(
            TRABAJO_INMEDIATO,
            ExistingWorkPolicy.REPLACE,
            trabajo
        )
    }

    fun cancelar() {
        // Invalidamos primero la configuración para que un Worker
        // que esté terminando deje de publicar avisos.
        preferencias.edit().clear().commit()

        workManager.cancelUniqueWork(TRABAJO_PERIODICO)
        workManager.cancelUniqueWork(TRABAJO_INMEDIATO)
    }

    companion object {
        private const val TRABAJO_PERIODICO =
            "revision_periodica_alertas"

        private const val TRABAJO_INMEDIATO =
            "revision_inmediata_alertas"
    }
}
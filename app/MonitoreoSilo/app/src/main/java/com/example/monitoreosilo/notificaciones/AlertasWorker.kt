package com.example.monitoreosilo.notificaciones

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.network.CredencialApi
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.SiloRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlin.coroutines.coroutineContext

class AlertasWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        CredencialApi.inicializar(applicationContext)
        val idGranja = inputData.getLong("id_granja", -1L)
        val tokenRevision = inputData.getString("token") ?: return Result.failure()
        if (idGranja <= 0L) return Result.failure()
        val prefs = applicationContext.getSharedPreferences("revision_alertas", Context.MODE_PRIVATE)
        val sesion = applicationContext.getSharedPreferences("sesion_usuario", Context.MODE_PRIVATE)
        fun vigente(): Boolean = prefs.getString("token", null) == tokenRevision &&
            prefs.getLong("id_granja", -1L) == idGranja &&
            prefs.getLong("id_usuario", -1L) == sesion.getLong("id_usuario", -2L)
        if (!vigente() || !CredencialApi.disponible()) return Result.success()
        val gestor = GestorNotificaciones(applicationContext)
        if (!gestor.estanHabilitadas()) return Result.success()
        return try {
            val db = AppDatabase.getInstance(applicationContext)
            val usuario = db.usuarioDao().obtenerUsuarioPorId(sesion.getLong("id_usuario", -1L)).first()
            if (usuario == null || !usuario.rol.operativo || !vigente()) return Result.success()
            val api = RetrofitClient.apiService
            val silosRepo = SiloRepository(db.siloDao(), api)
            val alertasRepo = AlertaRepository(db.alertaDao(), api)
            val resultadoSilos = silosRepo.sincronizarSilosPorGranja(idGranja)
            if (!vigente() || !CredencialApi.disponible()) return Result.success()
            if (resultadoSilos.isFailure) return Result.retry()
            val resultadoAlertas = alertasRepo.sincronizarAlertas()
            if (!vigente() || !CredencialApi.disponible()) return Result.success()
            if (resultadoAlertas.isFailure) return Result.retry()
            val silos = silosRepo.obtenerSilosPorGranja(idGranja).first().associateBy { it.id }
            val alertas = alertasRepo.obtenerAlertasPorGranja(idGranja).first()
            val ultimas = alertas.groupBy { it.idSilo }.values.mapNotNull { grupo ->
                grupo.maxWithOrNull(compareBy({ it.fecha }, { it.id }))
            }
            for (alerta in ultimas) {
                coroutineContext.ensureActive()
                if (!vigente() || !CredencialApi.disponible()) return Result.success()
                val silo = silos[alerta.idSilo] ?: continue
                if (!alerta.leida && silo.estadoSilo == alerta.tipo)
                    gestor.publicar(alerta, idGranja)
            }
            Result.success()
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { Result.retry() }
    }
}

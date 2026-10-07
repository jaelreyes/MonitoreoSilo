package com.example.monitoreosilo.notificaciones

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.monitoreosilo.MainActivity
import com.example.monitoreosilo.R
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo

class GestorNotificaciones(context: Context) {

    private val appContext = context.applicationContext

    private val preferencias = appContext.getSharedPreferences(
        "notificaciones_silos",
        Context.MODE_PRIVATE
    )

    init {
        crearCanales()
    }

    fun crearCanales() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(
                NotificationManager::class.java
            ) ?: return

            val canalAdvertencias = NotificationChannel(
                CANAL_ADVERTENCIAS,
                "Reposición recomendada",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Avisos de silos en nivel de advertencia"
            }

            val canalCriticos = NotificationChannel(
                CANAL_CRITICOS,
                "Niveles críticos",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos de reposición urgente de alimento"
            }

            val canalRecuperacion = NotificationChannel(
                CANAL_RECUPERACION,
                "Nivel normal recuperado",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description =
                    "Avisos de silos que recuperaron su nivel normal"
            }

            manager.createNotificationChannels(
                listOf(
                    canalAdvertencias,
                    canalCriticos,
                    canalRecuperacion
                )
            )
        }
    }

    fun estanHabilitadas(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permiso = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            )

            if (permiso != PackageManager.PERMISSION_GRANTED) {
                return false
            }
        }

        return NotificationManagerCompat
            .from(appContext)
            .areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    fun publicar(
        alerta: Alerta,
        idGranja: Long
    ): Boolean {
        if (alerta.leida) {
            return false
        }

        if (!estanHabilitadas()) {
            return false
        }

        val esCritica = alerta.tipo == EstadoSilo.CRITICO

        val canal = when (alerta.tipo) {
            EstadoSilo.CRITICO -> CANAL_CRITICOS
            EstadoSilo.ADVERTENCIA -> CANAL_ADVERTENCIAS
            EstadoSilo.NORMAL -> CANAL_RECUPERACION
        }

        val titulo = when (alerta.tipo) {
            EstadoSilo.CRITICO -> "Nivel crítico de alimento"
            EstadoSilo.ADVERTENCIA -> "Reposición recomendada"
            EstadoSilo.NORMAL -> "Nivel normal recuperado"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(
                NotificationManager::class.java
            ) ?: return false

            val canalNotificacion = manager
                .getNotificationChannel(canal)
                ?: return false

            if (
                canalNotificacion.importance ==
                NotificationManager.IMPORTANCE_NONE
            ) {
                return false
            }
        }

        val clave = "alerta_${alerta.id}_${alerta.fecha}"

        return synchronized(bloqueo) {
            if (preferencias.getBoolean(clave, false)) {
                return@synchronized false
            }

            val intent = Intent(
                appContext,
                MainActivity::class.java
            ).apply {
                action = Intent.ACTION_VIEW

                data = Uri.parse(
                    "monitoreosilo://alertas/$idGranja/${alerta.id}"
                )

                putExtra("abrir_alertas", true)
                putExtra("id_granja_alerta", idGranja)
                putExtra("id_silo_alerta", alerta.idSilo)

                flags =
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

            val pendiente = PendingIntent.getActivity(
                appContext,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            val notificacion = NotificationCompat.Builder(
                appContext,
                canal
            )
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(titulo)
                .setContentText(alerta.mensaje)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(alerta.mensaje)
                )
                .setPriority(
                    if (esCritica) {
                        NotificationCompat.PRIORITY_HIGH
                    } else {
                        NotificationCompat.PRIORITY_DEFAULT
                    }
                )
                .setContentIntent(pendiente)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .build()

            try {
                NotificationManagerCompat
                    .from(appContext)
                    .notify(clave, 0, notificacion)

                preferencias.edit()
                    .putBoolean(clave, true)
                    .apply()

                true
            } catch (e: SecurityException) {
                false
            }
        }
    }

    companion object {
        private const val CANAL_ADVERTENCIAS =
            "silos_advertencias"

        private const val CANAL_CRITICOS =
            "silos_criticos"

        private const val CANAL_RECUPERACION =
            "silos_recuperacion"

        private val bloqueo = Any()
    }
}
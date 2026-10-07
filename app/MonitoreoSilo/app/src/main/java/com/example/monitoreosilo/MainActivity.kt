package com.example.monitoreosilo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.monitoreosilo.ui.navigation.AppNavigation
import com.example.monitoreosilo.ui.theme.MonitoreoSiloTheme

class MainActivity : ComponentActivity() {

    private var idGranjaNotificacion by mutableStateOf<Long?>(null)
    private var idSiloNotificacion by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState != null) {
            idGranjaNotificacion = savedInstanceState
                .getLong(CLAVE_GRANJA_PENDIENTE, -1L)
                .takeIf { it > 0L }

            idSiloNotificacion = savedInstanceState
                .getLong(CLAVE_SILO_PENDIENTE, -1L)
                .takeIf { it > 0L }
        } else {
            recibirNotificacion(intent)
        }

        setContent {
            MonitoreoSiloTheme {
                AppNavigation(
                    idGranjaNotificacion = idGranjaNotificacion,
                    idSiloNotificacion = idSiloNotificacion,
                    onNotificacionConsumida = {
                        idGranjaNotificacion = null
                        idSiloNotificacion = null

                        intent.removeExtra("abrir_alertas")
                        intent.removeExtra("id_granja_alerta")
                        intent.removeExtra("id_silo_alerta")
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        recibirNotificacion(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong(
            CLAVE_GRANJA_PENDIENTE,
            idGranjaNotificacion ?: -1L
        )
        outState.putLong(
            CLAVE_SILO_PENDIENTE,
            idSiloNotificacion ?: -1L
        )
        super.onSaveInstanceState(outState)
    }

    private fun recibirNotificacion(intent: Intent?) {
        if (intent?.getBooleanExtra("abrir_alertas", false) != true) {
            return
        }

        idGranjaNotificacion = intent
            .getLongExtra("id_granja_alerta", -1L)
            .takeIf { it > 0L }

        idSiloNotificacion = intent
            .getLongExtra("id_silo_alerta", -1L)
            .takeIf { it > 0L }
    }

    companion object {
        private const val CLAVE_GRANJA_PENDIENTE =
            "granja_notificacion_pendiente"

        private const val CLAVE_SILO_PENDIENTE =
            "silo_notificacion_pendiente"
    }
}
package com.example.monitoreosilo.ui.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.monitoreosilo.notificaciones.GestorNotificaciones

@Composable
fun PermisoNotificaciones(
    onHabilitadas: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val gestor = remember(context) {
        GestorNotificaciones(context.applicationContext)
    }

    val preferencias = remember(context) {
        context.getSharedPreferences(
            "permisos_silos",
            Context.MODE_PRIVATE
        )
    }

    var habilitadas by remember {
        mutableStateOf(gestor.estanHabilitadas())
    }

    var errorAjustes by remember {
        mutableStateOf<String?>(null)
    }

    val callbackActual by rememberUpdatedState(onHabilitadas)

    val permisoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        habilitadas = gestor.estanHabilitadas()

        if (habilitadas) {
            callbackActual()
        }
    }

    DisposableEffect(lifecycleOwner, gestor) {
        val observador = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) {
                habilitadas = gestor.estanHabilitadas()

                if (habilitadas) {
                    callbackActual()
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observador)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observador)
        }
    }

    fun abrirAjustes() {
        val intent = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        ) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(
                    Settings.EXTRA_APP_PACKAGE,
                    context.packageName
                )
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        }

        try {
            context.startActivity(
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            errorAjustes =
                "No se pudieron abrir los ajustes de notificaciones."
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = if (habilitadas) {
                    "Notificaciones activadas"
                } else {
                    "Notificaciones desactivadas"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        TextButton(
            onClick = {
                errorAjustes = null

                if (habilitadas) {
                    abrirAjustes()
                } else if (
                    Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.TIRAMISU
                ) {
                    val yaSolicitado = preferencias.getBoolean(
                        "notificaciones_solicitadas",
                        false
                    )

                    val activity = context.buscarActivity()

                    val puedeSolicitarOtraVez =
                        activity?.shouldShowRequestPermissionRationale(
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == true

                    if (!yaSolicitado || puedeSolicitarOtraVez) {
                        preferencias.edit()
                            .putBoolean(
                                "notificaciones_solicitadas",
                                true
                            )
                            .apply()

                        permisoLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    } else {
                        abrirAjustes()
                    }
                } else {
                    abrirAjustes()
                }
            }
        ) {
            Text(
                text = if (habilitadas) {
                    "Configurar avisos"
                } else {
                    "Activar avisos"
                }
            )
        }

        errorAjustes?.let { mensaje ->
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun Context.buscarActivity(): Activity? {
    var actual: Context = this

    while (actual is ContextWrapper) {
        if (actual is Activity) {
            return actual
        }

        val siguiente = actual.baseContext
        if (siguiente === actual) return null

        actual = siguiente
    }

    return actual as? Activity
}
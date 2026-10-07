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
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
        GestorNotificaciones(context)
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

        context.startActivity(
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (habilitadas) {
                    "Notificaciones activadas"
                } else {
                    "Activa los avisos de reposición"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Text(
                text = "Recibe avisos de silos en advertencia " +
                        "o nivel crítico.",
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Button(
                onClick = {
                    if (habilitadas) {
                        abrirAjustes()

                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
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
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (habilitadas) {
                        "Configurar notificaciones"
                    } else {
                        "Activar notificaciones"
                    }
                )
            }
        }
    }
}

private fun Context.buscarActivity(): Activity? {
    var actual: Context = this

    while (actual is ContextWrapper) {
        if (actual is Activity) {
            return actual
        }

        actual = actual.baseContext
    }

    return null
}
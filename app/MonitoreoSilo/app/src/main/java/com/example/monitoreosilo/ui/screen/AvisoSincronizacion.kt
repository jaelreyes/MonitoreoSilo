package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AvisoSincronizacion(
    mensaje: String?,
    cargando: Boolean,
    onReintentar: () -> Unit,
    onCerrar: () -> Unit
) {
    AnimatedVisibility(visible = mensaje != null) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = mensaje.orEmpty(),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onReintentar,
                        enabled = !cargando
                    ) {
                        Text("Reintentar")
                    }

                    TextButton(onClick = onCerrar) {
                        Text("Cerrar aviso")
                    }
                }
            }
        }
    }
}
package com.example.monitoreosilo.ui.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun EstadoSincronizacion(cargando: Boolean, error: String?, ultima: LocalDateTime?) {
    val fecha = ultima?.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
    val mensaje = when {
        cargando -> "Actualizando datos…"
        error != null -> "No se completó la actualización. Se muestran los datos guardados." +
            (fecha?.let { " Última sincronización completa: $it." } ?: "")
        fecha != null -> "Datos sincronizados: $fecha"
        else -> "Datos guardados. Actualiza para comprobar los últimos cambios."
    }
    Text(mensaje, style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

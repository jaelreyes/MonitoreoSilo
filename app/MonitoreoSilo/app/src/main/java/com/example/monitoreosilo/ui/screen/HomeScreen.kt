package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas

@Composable
fun HomeScreen(
    usuario: Usuario,
    onVerSilos: () -> Unit,
    onVerAlertas: () -> Unit,
    onVerGranjas: () -> Unit,
    onVerResumen: () -> Unit
) {
    val context = LocalContext.current

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val rol = when (usuario.rol) {
        RolUsuario.OPERARIO -> "Operario"
        RolUsuario.SUPERVISOR -> "Supervisor"
        RolUsuario.JEFATURA -> "Jefatura"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Hola, ${
                        usuario.nombre.trim().substringBefore(' ')
                    }",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = rol,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "¿Qué quieres consultar?",
                    style = MaterialTheme.typography.titleMedium
                )

                when (usuario.rol) {
                    RolUsuario.OPERARIO -> {
                        AccesoInicio(
                            titulo = "Ver silos",
                            descripcion = "Consulta los silos de tu granja.",
                            icono = Icons.Default.List,
                            principal = true,
                            onClick = onVerSilos
                        )
                    }

                    RolUsuario.SUPERVISOR -> {
                        AccesoInicio(
                            titulo = "Ver granjas",
                            descripcion = "Elige una granja y consulta sus silos.",
                            icono = Icons.Default.Agriculture,
                            principal = true,
                            onClick = onVerGranjas
                        )
                    }

                    RolUsuario.JEFATURA -> {
                        AccesoInicio(
                            titulo = "Resumen y reportes",
                            descripcion = "Consulta existencias y exporta información.",
                            icono = Icons.Default.BarChart,
                            principal = true,
                            onClick = onVerResumen
                        )
                    }
                }

                AccesoInicio(
                    titulo = "Alertas",
                    descripcion = "Revisa los avisos de la granja activa.",
                    icono = Icons.Default.Notifications,
                    onClick = onVerAlertas
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            PermisoNotificaciones(
                onHabilitadas = {
                    programadorAlertas.revisarAhora()
                }
            )
        }
    }
}

@Composable
private fun AccesoInicio(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    principal: Boolean = false,
    onClick: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (principal) {
            colores.primaryContainer
        } else {
            colores.surface
        },
        contentColor = colores.onSurface,
        border = BorderStroke(
            1.dp,
            if (principal) {
                colores.primary.copy(alpha = 0.18f)
            } else {
                colores.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 88.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = colores.primary,
                modifier = Modifier.size(26.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )
            }

            Icon(
                imageVector =
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colores.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
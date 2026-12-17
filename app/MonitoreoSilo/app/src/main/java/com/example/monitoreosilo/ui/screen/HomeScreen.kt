package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import com.example.monitoreosilo.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.ui.res.vectorResource
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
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
    onVerResumen: () -> Unit,
    onNuevoMovimiento: () -> Unit = {}
) {
    if (!usuario.rol.operativo) return
    val iconoSilo = ImageVector.vectorResource(R.drawable.ic_silo)
    val iconoGranja = ImageVector.vectorResource(R.drawable.ic_granja)
    val context = LocalContext.current
    val programador = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val rol = when (usuario.rol) {
        RolUsuario.ADMINISTRADOR -> "Administrador"
        RolUsuario.OPERARIO -> "Operario"
        RolUsuario.SUPERVISOR -> "Supervisor"
        RolUsuario.JEFATURA -> "Jefatura"
    }

    val indicacion = when (usuario.rol) {
        RolUsuario.ADMINISTRADOR -> "Gestiona las cuentas de usuario."
        RolUsuario.OPERARIO -> "Consulta tus silos y registra las entradas o salidas de alimento."
        RolUsuario.SUPERVISOR -> "Revisa los avisos y consulta las granjas para coordinar la reposición."
        RolUsuario.JEFATURA -> "Consulta disponibilidad, consumos y reportes para apoyar decisiones."
    }

    val escala = LocalDensity.current.fontScale
    val configuracion = LocalConfiguration.current
    val horizontal =
        configuracion.screenWidthDp > configuracion.screenHeightDp

    val desplazamiento = key(horizontal) {
        rememberScrollState()
    }

    BoxWithConstraints(
        Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val amplia =
            horizontal && maxWidth >= 600.dp && escala <= 1.3f

        val perfil: @Composable () -> Unit = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.silos_inicio),
                    contentDescription = "Silos de almacenamiento de alimento",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (amplia) 100.dp else 130.dp)
                        .clip(MaterialTheme.shapes.medium)
                )

                Text(
                    "Hola, ${usuario.nombre.trim().substringBefore(' ')}",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    rol,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    indicacion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // NUEVO: integración de la API externa Open-Meteo
                ClimaCard()
            }
        }

        val accesos: @Composable () -> Unit = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Accesos rápidos",
                    style = MaterialTheme.typography.titleMedium
                )

                if (usuario.rol == RolUsuario.OPERARIO) {
                    AccesoInicio(
                        "Nuevo movimiento",
                        if (usuario.rol == RolUsuario.OPERARIO)
                            "Selecciona un silo de tu granja."
                        else
                            "Elige una granja y un silo.",
                        Icons.Default.AddCircleOutline,
                        onClick = onNuevoMovimiento
                    )
                }

                when (usuario.rol) {
                    RolUsuario.ADMINISTRADOR -> Unit

                    RolUsuario.OPERARIO -> {
                        AccesoInicio(
                            "Mis silos",
                            "Niveles, movimientos e incidencias.",
                            iconoSilo,
                            true,
                            onVerSilos
                        )

                        AccesoInicio(
                            "Alertas",
                            "",
                            Icons.Default.Notifications,
                            onClick = onVerAlertas
                        )
                    }

                    RolUsuario.SUPERVISOR -> {
                        AccesoInicio(
                            "Revisar alertas",
                            "Avisos por granja y silo.",
                            Icons.Default.Notifications,
                            true,
                            onVerAlertas
                        )

                        AccesoInicio(
                            "Granjas",
                            "",
                            iconoGranja,
                            onClick = onVerGranjas
                        )

                        AccesoInicio(
                            "Silos",
                            "Elige un silo para gestionar incidencias y reposiciones.",
                            iconoSilo,
                            onClick = onVerSilos
                        )
                    }

                    RolUsuario.JEFATURA -> {
                        AccesoInicio(
                            "Resumen y reportes",
                            "Alimento disponible y reportes PDF.",
                            Icons.Default.BarChart,
                            true,
                            onVerResumen
                        )

                        AccesoInicio(
                            "Consultar silos",
                            "Niveles, incidencias y reposiciones.",
                            iconoSilo,
                            onClick = onVerSilos
                        )

                        AccesoInicio(
                            "Alertas",
                            "",
                            Icons.Default.Notifications,
                            onClick = onVerAlertas
                        )

                        AccesoInicio(
                            "Granjas",
                            "",
                            iconoGranja,
                            onClick = onVerGranjas
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .widthIn(max = 1000.dp)
                .fillMaxSize()
                .verticalScroll(desplazamiento)
                .padding(if (horizontal) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (amplia) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(Modifier.weight(0.85f)) {
                        perfil()
                    }

                    Column(Modifier.weight(1.15f)) {
                        accesos()
                    }
                }
            } else {
                perfil()
                accesos()
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant
            )

            PermisoNotificaciones(
                onHabilitadas = {
                    programador.revisarAhora()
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
        color = if (principal)
            colores.primaryContainer
        else
            colores.surface,
        contentColor = if (principal)
            colores.onPrimaryContainer
        else
            colores.onSurface,
        border = BorderStroke(
            1.dp,
            colores.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .heightIn(
                    min = if (descripcion.isBlank()) 56.dp else 76.dp
                )
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                icono,
                contentDescription = null,
                tint = colores.primary,
                modifier = Modifier.size(26.dp)
            )

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    titulo,
                    style = MaterialTheme.typography.titleMedium
                )

                if (descripcion.isNotBlank()) {
                    Text(
                        descripcion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (principal)
                            colores.onPrimaryContainer
                        else
                            colores.onSurfaceVariant
                    )
                }
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

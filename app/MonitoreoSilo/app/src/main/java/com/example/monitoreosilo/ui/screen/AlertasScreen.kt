package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.ui.viewmodel.AlertaViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.format.DateTimeFormatter

@Composable
fun AlertasScreen(
    viewModel: AlertaViewModel,
    idGranja: Long,
    onSiloClick: (Long) -> Unit
) {
    val alertas by viewModel.alertas.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val soloPendientes by viewModel.soloPendientes.collectAsStateWithLifecycle()
    val marcando by viewModel.marcando.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(viewModel, idGranja, lifecycleOwner) {
        if (idGranja <= 0L) return@LaunchedEffect

        lifecycleOwner.lifecycle.repeatOnLifecycle(
            Lifecycle.State.RESUMED
        ) {
            while (isActive) {
                viewModel.cargarAlertas(idGranja)
                delay(30_000L)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Alertas",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Revisa los avisos de reposición de tu granja.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !soloPendientes,
                    onClick = {
                        viewModel.cambiarFiltro(false)
                    },
                    label = {
                        Text("Todas")
                    }
                )

                FilterChip(
                    selected = soloPendientes,
                    onClick = {
                        viewModel.cambiarFiltro(true)
                    },
                    label = {
                        Text("Pendientes")
                    }
                )

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = {
                        viewModel.cargarAlertas(idGranja)
                    },
                    enabled = !cargando && idGranja > 0L
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar alertas"
                    )
                }
            }

            AnimatedVisibility(visible = error != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = error.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )

                        TextButton(
                            onClick = {
                                viewModel.limpiarError()
                            }
                        ) {
                            Text("Cerrar aviso")
                        }
                    }
                }
            }
        }

        if (cargando) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (alertas.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        cargando ->
                            "Actualizando alertas…"

                        soloPendientes ->
                            "No hay alertas pendientes guardadas para esta granja."

                        else ->
                            "No hay alertas guardadas para esta granja."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    items = alertas,
                    key = { alerta -> alerta.id }
                ) { alerta ->
                    AlertaCard(
                        alerta = alerta,
                        guardando = alerta.id in marcando,
                        onVerSilo = {
                            onSiloClick(alerta.idSilo)
                        },
                        onMarcarLeida = {
                            viewModel.marcarLeida(alerta.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertaCard(
    alerta: Alerta,
    guardando: Boolean,
    onVerSilo: () -> Unit,
    onMarcarLeida: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    val titulo = when (alerta.tipo) {
        EstadoSilo.CRITICO -> "Nivel crítico"
        EstadoSilo.ADVERTENCIA -> "Reposición recomendada"
        EstadoSilo.NORMAL -> "Nivel normal recuperado"
    }

    val colorEstado = when (alerta.tipo) {
        EstadoSilo.CRITICO -> colores.error
        EstadoSilo.ADVERTENCIA -> colores.tertiary
        EstadoSilo.NORMAL -> colores.primary
    }

    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = colores.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (alerta.leida) {
                        Icons.Default.CheckCircleOutline
                    } else {
                        Icons.Default.WarningAmber
                    },
                    contentDescription = null,
                    tint = colorEstado
                )

                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = if (alerta.leida) {
                    "Leída"
                } else {
                    "Pendiente de lectura"
                },
                style = MaterialTheme.typography.labelLarge,
                color = colorEstado
            )

            Text(
                text = alerta.mensaje,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = alerta.fecha.format(formatoFecha),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )

            OutlinedButton(
                onClick = onVerSilo,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ver silo")
            }

            if (!alerta.leida) {
                Button(
                    onClick = onMarcarLeida,
                    enabled = !guardando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (guardando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colores.onPrimary,
                            strokeWidth = 2.dp
                        )

                        Spacer(Modifier.width(8.dp))
                        Text("Guardando…")
                    } else {
                        Text("Marcar como leída")
                    }
                }
            }
        }
    }
}
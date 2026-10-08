package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.ui.viewmodel.AlertaViewModel
import com.example.monitoreosilo.ui.viewmodel.FiltroAlertas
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
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val marcando by viewModel.marcando.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val colores = MaterialTheme.colorScheme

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

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = 20.dp,
                vertical = 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Alertas",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            text = "Avisos de nivel y reposición.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.cargarAlertas(idGranja)
                        },
                        enabled = !cargando && idGranja > 0L
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar alertas",
                            tint = colores.primary
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FiltroAlertas.entries.forEach { opcion ->
                        FilterChip(
                            selected = filtro == opcion,
                            onClick = {
                                viewModel.cambiarFiltro(opcion)
                            },
                            label = {
                                Text(opcion.etiqueta)
                            }
                        )
                    }
                }
            }

            if (error != null) {
                item {
                    AvisoSincronizacion(
                        mensaje = error,
                        cargando = cargando,
                        onReintentar = {
                            viewModel.cargarAlertas(idGranja)
                        },
                        onCerrar = {
                            viewModel.limpiarError()
                        }
                    )
                }
            }

            if (cargando) {
                item {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                    )
                }
            }

            if (alertas.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircleOutline,
                            contentDescription = null,
                            tint = colores.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )

                        Text(
                            text = if (cargando) {
                                "Actualizando alertas…"
                            } else {
                                when (filtro) {
                                    FiltroAlertas.TODAS ->
                                        "No hay alertas guardadas"

                                    FiltroAlertas.PENDIENTES ->
                                        "No hay alertas pendientes"

                                    FiltroAlertas.LEIDAS ->
                                        "No hay alertas leídas"
                                }
                            },
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = when (filtro) {
                                FiltroAlertas.TODAS ->
                                    "Los avisos de esta granja aparecerán aquí."

                                FiltroAlertas.PENDIENTES ->
                                    "Aquí se muestran los avisos sin leer."

                                FiltroAlertas.LEIDAS ->
                                    "Aquí se muestran los avisos que marcaste como leídos."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Más recientes primero",
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.onSurfaceVariant
                    )
                }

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
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = colores.surface
        ),
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (alerta.tipo == EstadoSilo.NORMAL) {
                        Icons.Default.CheckCircleOutline
                    } else {
                        Icons.Default.WarningAmber
                    },
                    contentDescription = null,
                    tint = colorEstado,
                    modifier = Modifier.size(22.dp)
                )

                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorEstado,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = alerta.mensaje,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = alerta.fecha.format(formatoFecha),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )

            Text(
                text = if (alerta.leida) "Leída" else "Pendiente",
                style = MaterialTheme.typography.labelMedium,
                color = if (alerta.leida) {
                    colores.onSurfaceVariant
                } else {
                    colores.primary
                }
            )

            Column(
                horizontalAlignment = Alignment.Start
            ) {
                TextButton(
                    onClick = onVerSilo,
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Text("Ver silo")
                }

                if (!alerta.leida) {
                    TextButton(
                        onClick = onMarcarLeida,
                        enabled = !guardando,
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        if (guardando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )

                            Spacer(Modifier.width(8.dp))

                            Text("Guardando…")
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(Modifier.width(6.dp))

                            Text("Marcar como leída")
                        }
                    }
                }
            }
        }
    }
}
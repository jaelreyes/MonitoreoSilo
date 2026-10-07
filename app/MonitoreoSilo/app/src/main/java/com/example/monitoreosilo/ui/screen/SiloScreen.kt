package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SilosScreen(
    viewModel: SiloListViewModel,
    idGranja: Long,
    onSiloClick: (Long) -> Unit
) {
    val silos by viewModel.silos.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(idGranja) {
        viewModel.cargarSilos(idGranja)
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Silos de la granja",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Consulta el nivel y estado del alimento.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AvisoSincronizacion(
                mensaje = error,
                cargando = cargando,
                onReintentar = {
                    viewModel.cargarSilos(idGranja)
                },
                onCerrar = {
                    viewModel.limpiarError()
                }
            )

            OutlinedButton(
                onClick = {
                    viewModel.cargarSilos(idGranja)
                },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (cargando) {
                        "Actualizando…"
                    } else {
                        "Actualizar datos"
                    }
                )
            }
        }

        if (cargando && silos.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (cargando && silos.isEmpty()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (silos.isEmpty()) {
                Text(
                    text = "No hay silos guardados para esta granja.",
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(
                        items = silos,
                        key = { silo -> silo.id }
                    ) { silo ->
                        SiloCard(
                            silo = silo,
                            onClick = {
                                onSiloClick(silo.id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SiloCard(
    silo: Silo,
    onClick: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    val colorEstado = when (silo.estadoSilo) {
        EstadoSilo.NORMAL -> colores.primary
        EstadoSilo.ADVERTENCIA -> colores.tertiary
        EstadoSilo.CRITICO -> colores.error
    }

    val fondoEstado = when (silo.estadoSilo) {
        EstadoSilo.NORMAL -> colores.primaryContainer
        EstadoSilo.ADVERTENCIA -> colores.tertiaryContainer
        EstadoSilo.CRITICO -> colores.errorContainer
    }

    val textoSobreFondo = when (silo.estadoSilo) {
        EstadoSilo.NORMAL -> colores.onPrimaryContainer
        EstadoSilo.ADVERTENCIA -> colores.onTertiaryContainer
        EstadoSilo.CRITICO -> colores.onErrorContainer
    }

    val textoEstado = when (silo.estadoSilo) {
        EstadoSilo.NORMAL -> "Normal"
        EstadoSilo.ADVERTENCIA -> "Reponer pronto"
        EstadoSilo.CRITICO -> "Nivel crítico"
    }

    val proporcion = if (silo.capacidadTotal > 0) {
        (silo.nivelActual / silo.capacidadTotal)
            .takeIf { it.isFinite() }
            ?.coerceIn(0.0, 1.0)
            ?.toFloat()
            ?: 0f
    } else {
        0f
    }

    val progresoAnimado by animateFloatAsState(
        targetValue = proporcion,
        animationSpec = tween(durationMillis = 700),
        label = "Nivel del silo"
    )

    val formatoNumero = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }
    }

    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = fondoEstado
                ) {
                    Icon(
                        imageVector = Icons.Default.Agriculture,
                        contentDescription = null,
                        tint = textoSobreFondo,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = silo.codigo,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Alimento disponible",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                }

                Text(
                    text = "${silo.porcentajeDisponible}%",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorEstado
                )
            }

            LinearProgressIndicator(
                progress = { progresoAnimado },
                color = colorEstado,
                trackColor = fondoEstado,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${formatoNumero.format(silo.nivelActual)} kg",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Capacidad: " +
                            "${formatoNumero.format(silo.capacidadTotal)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
            }

            Surface(
                shape = MaterialTheme.shapes.small,
                color = fondoEstado
            ) {
                Text(
                    text = textoEstado,
                    color = textoSobreFondo,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 7.dp
                    )
                )
            }

            Text(
                text = "Actualizado: " +
                        silo.fechaActualizacion.format(formatoFecha),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }
    }
}
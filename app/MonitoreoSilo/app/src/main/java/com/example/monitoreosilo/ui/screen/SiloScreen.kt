package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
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

    LaunchedEffect(viewModel, idGranja) {
        viewModel.cargarSilos(idGranja)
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
                            text = "Silos",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            text = "Consulta el alimento disponible.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.cargarSilos(idGranja)
                        },
                        enabled = !cargando
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar silos",
                            tint = MaterialTheme.colorScheme.primary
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
                            viewModel.cargarSilos(idGranja)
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

            if (silos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (cargando) {
                                    "Cargando silos…"
                                } else {
                                    "No hay silos disponibles"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                text = if (cargando) {
                                    "Consultando los datos de esta granja."
                                } else {
                                    "Actualiza para consultar los datos de esta granja."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = if (silos.size == 1) {
                            "1 silo"
                        } else {
                            "${silos.size} silos"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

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
        EstadoSilo.ADVERTENCIA -> "Advertencia"
        EstadoSilo.CRITICO -> "Crítico"
    }

    val proporcion = if (
        silo.capacidadTotal.isFinite() &&
        silo.capacidadTotal > 0 &&
        silo.nivelActual.isFinite()
    ) {
        (silo.nivelActual / silo.capacidadTotal)
            .coerceIn(0.0, 1.0)
            .toFloat()
    } else {
        0f
    }

    val porcentaje = (proporcion * 100).toInt()

    val progresoAnimado by animateFloatAsState(
        targetValue = proporcion,
        animationSpec = tween(durationMillis = 500),
        label = "Nivel del silo ${silo.id}"
    )

    val formatoNumero = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = colores.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = colores.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = silo.codigo,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colores.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = fondoEstado,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = textoEstado,
                        style = MaterialTheme.typography.labelMedium,
                        color = textoSobreFondo,
                        modifier = Modifier.padding(
                            horizontal = 10.dp,
                            vertical = 5.dp
                        )
                    )
                }

                Spacer(Modifier.weight(1f))

                Text(
                    text = "$porcentaje%",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorEstado
                )
            }

            LinearProgressIndicator(
                progress = { progresoAnimado },
                color = colorEstado,
                trackColor = colores.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.small)
            )

            Text(
                text = "${formatoNumero.format(silo.nivelActual)} kg disponibles",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )
        }
    }
}
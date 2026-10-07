package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.ui.viewmodel.SiloDetailViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SiloDetailScreen(
    viewModel: SiloDetailViewModel,
    idSilo: Long,
    onRegistrarMovimiento: () -> Unit
) {
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val historial by viewModel.historial.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(idSilo) {
        viewModel.cargarDetalle(idSilo)
    }

    val datosSilo = silo

    if (datosSilo == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (cargando) {
                CircularProgressIndicator()

                Spacer(Modifier.height(16.dp))

                Text("Cargando el silo…")
            } else {
                Text(
                    text = "No hay datos locales de este silo.",
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(Modifier.height(16.dp))

                AvisoSincronizacion(
                    mensaje = error,
                    cargando = cargando,
                    onReintentar = {
                        viewModel.cargarDetalle(idSilo)
                    },
                    onCerrar = {
                        viewModel.limpiarError()
                    }
                )
            }
        }

        return
    }

    val colores = MaterialTheme.colorScheme

    val colorEstado = when (datosSilo.estadoSilo) {
        EstadoSilo.NORMAL -> colores.primary
        EstadoSilo.ADVERTENCIA -> colores.tertiary
        EstadoSilo.CRITICO -> colores.error
    }

    val fondoEstado = when (datosSilo.estadoSilo) {
        EstadoSilo.NORMAL -> colores.primaryContainer
        EstadoSilo.ADVERTENCIA -> colores.tertiaryContainer
        EstadoSilo.CRITICO -> colores.errorContainer
    }

    val textoEstado = when (datosSilo.estadoSilo) {
        EstadoSilo.NORMAL -> "Nivel normal"
        EstadoSilo.ADVERTENCIA -> "Programar reposición"
        EstadoSilo.CRITICO -> "Reposición urgente"
    }

    val proporcion = if (datosSilo.capacidadTotal > 0) {
        (datosSilo.nivelActual / datosSilo.capacidadTotal)
            .takeIf { it.isFinite() }
            ?.coerceIn(0.0, 1.0)
            ?.toFloat()
            ?: 0f
    } else {
        0f
    }

    val progreso by animateFloatAsState(
        targetValue = proporcion,
        animationSpec = tween(700),
        label = "Nivel del detalle"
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = datosSilo.codigo,
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text(
                        text = "Detalle del silo",
                        color = colores.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        viewModel.cargarDetalle(idSilo)
                    },
                    enabled = !cargando
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar silo"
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
                        viewModel.cargarDetalle(idSilo)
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
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = colores.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Alimento disponible",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "${datosSilo.porcentajeDisponible}%",
                        style = MaterialTheme.typography.displaySmall,
                        color = colorEstado
                    )

                    LinearProgressIndicator(
                        progress = { progreso },
                        color = colorEstado,
                        trackColor = fondoEstado,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(MaterialTheme.shapes.small)
                    )

                    Text(
                        text = "${formatoNumero.format(datosSilo.nivelActual)} kg",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Text(
                        text = "Capacidad total: " +
                                "${formatoNumero.format(datosSilo.capacidadTotal)} kg",
                        color = colores.onSurfaceVariant
                    )

                    Text(
                        text = textoEstado,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorEstado
                    )

                    Text(
                        text = "Actualizado: " +
                                datosSilo.fechaActualizacion.format(formatoFecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = onRegistrarMovimiento,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text("Registrar movimiento")
            }
        }

        item {
            Text(
                text = "Historial de movimientos",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (historial.isEmpty()) {
            item {
                Text(
                    text = if (cargando) {
                        "Actualizando historial…"
                    } else {
                        "No hay movimientos guardados para este silo."
                    },
                    color = colores.onSurfaceVariant
                )
            }
        } else {
            items(
                items = historial,
                key = { movimiento -> movimiento.id }
            ) { movimiento ->
                val esCarga =
                    movimiento.tipoMovimiento == TipoMovimiento.CARGA

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = colores.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = etiquetaMovimiento(
                                movimiento.tipoMovimiento
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = "${if (esCarga) "+" else "-"}" +
                                    "${formatoNumero.format(movimiento.cantidad)} kg",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (esCarga) {
                                colores.primary
                            } else {
                                colores.onSurface
                            }
                        )

                        Text(
                            text = movimiento.fecha.format(formatoFecha),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun etiquetaMovimiento(
    tipo: TipoMovimiento
): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}
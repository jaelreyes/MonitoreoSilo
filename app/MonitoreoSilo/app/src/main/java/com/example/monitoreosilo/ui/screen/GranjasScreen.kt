package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.ui.viewmodel.GranjaViewModel

@Composable
fun GranjasScreen(
    viewModel: GranjaViewModel,
    idGranjaSeleccionada: Long,
    onSeleccionarGranja: (Long) -> Unit
) {
    val granjas by viewModel.granjas.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val colores = MaterialTheme.colorScheme

    val granjasOrdenadas = remember(granjas) {
        granjas.sortedBy { it.nombre.lowercase() }
    }

    LaunchedEffect(viewModel) {
        viewModel.cargarGranjas()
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
                            text = "Granjas",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            text = "Elige una granja para ver sus silos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.cargarGranjas()
                        },
                        enabled = !cargando
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualizar granjas",
                            tint = colores.primary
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
                            viewModel.cargarGranjas()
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

            if (granjasOrdenadas.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Agriculture,
                            contentDescription = null,
                            tint = colores.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )

                        Text(
                            text = if (cargando) {
                                "Cargando granjas…"
                            } else {
                                "No hay granjas guardadas"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(
                            text = if (cargando) {
                                "Consultando los datos disponibles."
                            } else {
                                "Actualiza para consultar las granjas."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = if (granjasOrdenadas.size == 1) {
                            "1 granja"
                        } else {
                            "${granjasOrdenadas.size} granjas"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.onSurfaceVariant,
                        modifier = Modifier.padding(
                            top = 8.dp,
                            bottom = 4.dp
                        )
                    )
                }

                items(
                    items = granjasOrdenadas,
                    key = { granja -> granja.id }
                ) { granja ->
                    GranjaCard(
                        granja = granja,
                        seleccionada = granja.id == idGranjaSeleccionada,
                        onClick = {
                            onSeleccionarGranja(granja.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GranjaCard(
    granja: Granja,
    seleccionada: Boolean,
    onClick: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = colores.surface
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (seleccionada) {
                colores.primary
            } else {
                colores.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = colores.primaryContainer,
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Default.Agriculture,
                    contentDescription = null,
                    tint = colores.onPrimaryContainer,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(24.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = granja.nombre,
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = granja.ubicacion.ifBlank {
                        "Ubicación no informada"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )

                if (seleccionada) {
                    Text(
                        text = "Seleccionada",
                        style = MaterialTheme.typography.labelMedium,
                        color = colores.primary
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colores.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
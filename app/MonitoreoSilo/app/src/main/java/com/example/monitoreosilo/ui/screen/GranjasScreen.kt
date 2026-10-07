package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

    LaunchedEffect(Unit) {
        viewModel.cargarGranjas()
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Granjas",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        viewModel.cargarGranjas()
                    },
                    enabled = !cargando
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar granjas"
                    )
                }
            }

            Text(
                text = "Selecciona una granja para consultar sus silos.",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )

            AnimatedVisibility(visible = error != null) {
                Surface(
                    color = colores.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = error.orEmpty(),
                            color = colores.onErrorContainer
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

        if (granjas.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (cargando) {
                        "Actualizando granjas…"
                    } else {
                        "No hay granjas guardadas para mostrar."
                    },
                    color = colores.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    items = granjas,
                    key = { granja -> granja.id }
                ) { granja ->
                    val seleccionada =
                        granja.id == idGranjaSeleccionada

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSeleccionarGranja(granja.id)
                            },
                        shape = MaterialTheme.shapes.large,
                        border = if (seleccionada) {
                            BorderStroke(2.dp, colores.primary)
                        } else {
                            null
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = colores.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                color = colores.primaryContainer,
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Agriculture,
                                    contentDescription = null,
                                    tint = colores.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .size(28.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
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

                                Text(
                                    text = if (seleccionada) {
                                        "Granja seleccionada"
                                    } else {
                                        "Toca para consultar"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colores.primary
                                )
                            }

                            if (seleccionada) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Seleccionada",
                                    tint = colores.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
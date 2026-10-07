package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.ui.viewmodel.ResumenViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ResumenScreen(
    viewModel: ResumenViewModel,
    idGranja: Long
) {
    val resumen by viewModel.resumen.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val colores = MaterialTheme.colorScheme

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

    val ocupacionAnimada by animateFloatAsState(
        targetValue = (resumen.porcentajeOcupacion / 100).toFloat(),
        animationSpec = tween(700),
        label = "Ocupación total"
    )

    LaunchedEffect(idGranja) {
        viewModel.cargarResumen(idGranja)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Resumen de la granja",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = {
                    viewModel.cargarResumen(idGranja)
                },
                enabled = !cargando
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar resumen"
                )
            }
        }

        Text(
            text = "Existencias y movimientos para apoyar la reposición.",
            color = colores.onSurfaceVariant
        )

        if (cargando) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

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

        if (resumen.totalSilos == 0) {
            Text(
                text = if (cargando) {
                    "Preparando el resumen…"
                } else {
                    "No hay datos de silos guardados para esta granja."
                },
                color = colores.onSurfaceVariant
            )
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = colores.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Alimento disponible",
                        style = MaterialTheme.typography.titleMedium,
                        color = colores.onPrimaryContainer
                    )

                    Text(
                        text = "${formatoNumero.format(resumen.alimentoDisponible)} kg",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colores.onPrimaryContainer
                    )

                    LinearProgressIndicator(
                        progress = { ocupacionAnimada },
                        color = colores.primary,
                        trackColor = colores.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(MaterialTheme.shapes.small)
                    )

                    Text(
                        text = "${formatoNumero.format(resumen.porcentajeOcupacion)}% " +
                                "de la capacidad total",
                        color = colores.onPrimaryContainer
                    )

                    Text(
                        text = "Capacidad: " +
                                "${formatoNumero.format(resumen.capacidadTotal)} kg",
                        color = colores.onPrimaryContainer
                    )
                }
            }

            Text(
                text = "${resumen.totalSilos} silos registrados",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IndicadorResumen(
                    titulo = "Críticos",
                    valor = resumen.silosCriticos.toString(),
                    destacar = resumen.silosCriticos > 0,
                    modifier = Modifier.weight(1f)
                )

                IndicadorResumen(
                    titulo = "En advertencia",
                    valor = resumen.silosAdvertencia.toString(),
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Últimos siete días",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = "Desde " +
                        resumen.fechaCorte.minusDays(7).format(formatoFecha) +
                        "\nhasta " +
                        resumen.fechaCorte.format(formatoFecha),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )

            IndicadorResumen(
                titulo = "Consumo registrado",
                valor = "${formatoNumero.format(resumen.consumo7Dias)} kg",
                modifier = Modifier.fillMaxWidth()
            )

            IndicadorResumen(
                titulo = "Cargas registradas",
                valor = "${formatoNumero.format(resumen.cargas7Dias)} kg",
                modifier = Modifier.fillMaxWidth()
            )

            IndicadorResumen(
                titulo = "Descargas registradas",
                valor = "${formatoNumero.format(resumen.descargas7Dias)} kg",
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = "${resumen.movimientos7Dias} movimientos " +
                        "guardados dentro del período.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Resumen calculado con los datos del teléfono. " +
                        "Los totales pueden estar incompletos si falta sincronizar.",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IndicadorResumen(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    destacar: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                color = if (destacar) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}
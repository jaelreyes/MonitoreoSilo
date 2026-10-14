package com.example.monitoreosilo.ui.screen

import android.app.DatePickerDialog
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.example.monitoreosilo.ui.viewmodel.FiltroTipoHistorial
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.ui.viewmodel.SiloDetailViewModel
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SiloDetailScreen(
    viewModel: SiloDetailViewModel,
    idSilo: Long,
    onRegistrarMovimiento: () -> Unit,
    puedeRegistrarMovimiento: Boolean = false
) {
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val historial by viewModel.historial.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val ultimaSincronizacion by viewModel.ultimaSincronizacion.collectAsStateWithLifecycle()
    val filtroTipo by viewModel.filtroTipo.collectAsStateWithLifecycle()
    val filtroFechas by viewModel.filtroFechas.collectAsStateWithLifecycle()
    val errorFiltro by viewModel.errorFiltro.collectAsStateWithLifecycle()

    var pestaña by rememberSaveable(idSilo) {
        mutableStateOf(0)
    }

    // 0: cerrado, 1: Desde, 2: Hasta.
    var calendario by rememberSaveable(idSilo) {
        mutableStateOf(0)
    }

    val context = LocalContext.current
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

    val formatoDia = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy")
    }

    LaunchedEffect(viewModel, idSilo) {
        viewModel.cargarDetalle(idSilo)
    }

    if (calendario != 0) {
        DisposableEffect(calendario, context, viewModel) {
            val elegirDesde = calendario == 1

            val inicial = if (elegirDesde) {
                filtroFechas.desde ?: filtroFechas.hasta ?: LocalDate.now()
            } else {
                filtroFechas.hasta ?: filtroFechas.desde ?: LocalDate.now()
            }

            val dialogo = DatePickerDialog(
                context,
                { _, año, mes, dia ->
                    val seleccionada = LocalDate.of(año, mes + 1, dia)

                    if (elegirDesde) {
                        viewModel.cambiarDesde(seleccionada)
                    } else {
                        viewModel.cambiarHasta(seleccionada)
                    }

                    calendario = 0
                },
                inicial.year,
                inicial.monthValue - 1,
                inicial.dayOfMonth
            )

            dialogo.setTitle(
                if (elegirDesde) "Fecha desde" else "Fecha hasta"
            )

            dialogo.setOnDismissListener {
                calendario = 0
            }

            dialogo.show()

            onDispose {
                dialogo.setOnDismissListener(null)
                dialogo.dismiss()
            }
        }
    }

    val datosSilo = silo?.takeIf { it.id == idSilo }

    val movimientos = historial.filter {
        it.idSilo == idSilo
    }

    val filtroActivo =
        filtroFechas.desde != null || filtroFechas.hasta != null ||
            filtroTipo != FiltroTipoHistorial.TODOS

    val proporcion = datosSilo?.let { datos ->
        if (
            datos.capacidadTotal.isFinite() &&
            datos.capacidadTotal > 0 &&
            datos.nivelActual.isFinite()
        ) {
            (datos.nivelActual / datos.capacidadTotal)
                .coerceIn(0.0, 1.0)
                .toFloat()
        } else {
            0f
        }
    } ?: 0f

    val progreso by animateFloatAsState(
        targetValue = proporcion,
        animationSpec = tween(500),
        label = "Nivel del detalle"
    )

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            text = datosSilo?.codigo ?: "Detalle del silo",
                            style = MaterialTheme.typography.headlineMedium
                        )

                        Text(
                            text = "Nivel e historial de alimento",
                            style = MaterialTheme.typography.bodyMedium,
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
                            contentDescription = "Actualizar detalle",
                            tint = colores.primary
                        )
                    }
                }
            }

            item {
                EstadoSincronizacion(cargando, error, ultimaSincronizacion)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                    )
                }
            }

            if (datosSilo == null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (cargando) {
                                "Cargando silo…"
                            } else {
                                "No hay datos guardados de este silo."
                            },
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (!cargando) {
                            Text(
                                text = "Actualiza el listado de silos y vuelve a abrir el detalle.",
                                color = colores.onSurfaceVariant
                            )

                            OutlinedButton(
                                onClick = {
                                    viewModel.cargarDetalle(idSilo)
                                }
                            ) {
                                Text("Reintentar")
                            }
                        }
                    }
                }
            } else {
                item {
                    TabRow(
                        selectedTabIndex = pestaña,
                        containerColor = colores.background,
                        contentColor = colores.primary
                    ) {
                        Tab(
                            selected = pestaña == 0,
                            onClick = { pestaña = 0 },
                            text = { Text("Nivel") }
                        )

                        Tab(
                            selected = pestaña == 1,
                            onClick = { pestaña = 1 },
                            text = { Text("Historial") }
                        )
                    }
                }

                if (pestaña == 0) {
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

                    val textoSobreFondo = when (datosSilo.estadoSilo) {
                        EstadoSilo.NORMAL -> colores.onPrimaryContainer
                        EstadoSilo.ADVERTENCIA -> colores.onTertiaryContainer
                        EstadoSilo.CRITICO -> colores.onErrorContainer
                    }

                    val textoEstado = when (datosSilo.estadoSilo) {
                        EstadoSilo.NORMAL -> "Normal"
                        EstadoSilo.ADVERTENCIA -> "Advertencia"
                        EstadoSilo.CRITICO -> "Crítico"
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = colores.surface
                            ),
                            border = BorderStroke(1.dp, colores.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Alimento disponible",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colores.onSurfaceVariant
                                )

                                Text(
                                    text = "${(proporcion * 100).toInt()}%",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = colorEstado
                                )

                                LinearProgressIndicator(
                                    progress = { progreso },
                                    color = colorEstado,
                                    trackColor = colores.surfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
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

                                Surface(
                                    color = fondoEstado,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = textoEstado,
                                        color = textoSobreFondo,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 6.dp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = when (datosSilo.estadoSilo) {
                                EstadoSilo.NORMAL ->
                                    "El silo tiene un nivel normal de alimento."

                                EstadoSilo.ADVERTENCIA ->
                                    "Programa la reposición de alimento."

                                EstadoSilo.CRITICO ->
                                    "Se necesita reponer alimento con urgencia."
                            },
                            color = colorEstado,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (puedeRegistrarMovimiento) {
                        item {
                            Button(
                                onClick = onRegistrarMovimiento,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text("Registrar movimiento")
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Última actualización: " +
                                    datosSilo.fechaActualizacion.format(formatoFecha),
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                } else {
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Tipo de movimiento", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FiltroTipoHistorial.entries.forEach { opcion ->
                                    FilterChip(
                                        selected = filtroTipo == opcion,
                                        onClick = { viewModel.cambiarTipo(opcion) },
                                        label = { Text(opcion.etiqueta) }
                                    )
                                }
                            }

                            Text(
                                text = "Filtrar por fecha",
                                style = MaterialTheme.typography.titleMedium
                            )

                            OutlinedButton(
                                onClick = { calendario = 1 },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "Desde: " +
                                            (filtroFechas.desde?.format(formatoDia)
                                                ?: "Sin límite")
                                )
                            }

                            OutlinedButton(
                                onClick = { calendario = 2 },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "Hasta: " +
                                            (filtroFechas.hasta?.format(formatoDia)
                                                ?: "Sin límite")
                                )
                            }

                            if (errorFiltro != null) {
                                Text(
                                    text = errorFiltro.orEmpty(),
                                    color = colores.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            if (filtroActivo || errorFiltro != null) {
                                TextButton(
                                    onClick = {
                                        viewModel.limpiarFiltros()
                                    }
                                ) {
                                    Text("Limpiar filtros")
                                }
                            }
                        }
                    }

                    if (movimientos.isEmpty()) {
                        item {
                            Text(
                                text = when {
                                    cargando -> "Actualizando historial…"
                                    filtroActivo ->
                                        "No hay movimientos que coincidan con los filtros."
                                    else ->
                                        "No hay movimientos guardados para este silo."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colores.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = "${movimientos.size} movimiento(s) · " +
                                        "Más recientes primero",
                                style = MaterialTheme.typography.labelLarge,
                                color = colores.onSurfaceVariant
                            )
                        }

                        items(
                            items = movimientos,
                            key = { it.id }
                        ) { movimiento ->
                            val esCarga =
                                movimiento.tipoMovimiento == TipoMovimiento.CARGA

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                colors = CardDefaults.cardColors(
                                    containerColor = colores.surface
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    colores.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = etiquetaMovimiento(
                                            movimiento.tipoMovimiento
                                        ),
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(
                                        text = "${if (esCarga) "+" else "−"}" +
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

                                    val nivelAnterior = movimiento.nivelAnterior
                                    val nivelPosterior = movimiento.nivelPosterior

                                    if (nivelAnterior != null && nivelPosterior != null) {
                                        HorizontalDivider(
                                            color = colores.outlineVariant
                                        )

                                        Text(
                                            text = "Nivel de alimento",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colores.onSurfaceVariant
                                        )

                                        Text(
                                            text = "Antes: ${formatoNumero.format(nivelAnterior)} kg",
                                            style = MaterialTheme.typography.bodyMedium
                                        )

                                        Text(
                                            text = "Después: ${formatoNumero.format(nivelPosterior)} kg",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    } else {
                                        Text(
                                            text = "Movimiento antiguo sin niveles registrados.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colores.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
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

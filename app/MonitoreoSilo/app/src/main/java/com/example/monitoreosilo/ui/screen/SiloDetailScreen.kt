package com.example.monitoreosilo.ui.screen

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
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
import androidx.compose.material.icons.filled.ArrowDropDown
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
    puedeRegistrarMovimiento: Boolean = false,
    onVerSeguimiento: () -> Unit = {}
) {
    val nombreGranja by viewModel.nombreGranja.collectAsStateWithLifecycle()
    val estimacion by viewModel.estimacion.collectAsStateWithLifecycle()
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val movimientosSinFiltrar by viewModel.movimientosSinFiltrar.collectAsStateWithLifecycle()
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

    var nivelesMasRecientes by rememberSaveable(idSilo) { mutableStateOf(true) }
    var menuOrdenNiveles by remember(idSilo) { mutableStateOf(false) }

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
                            text = nombreGranja.ifBlank { "Nivel e historial de alimento" },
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
                            text = { Text("Resumen") }
                        )

                        Tab(
                            selected = pestaña == 1,
                            onClick = { pestaña = 1 },
                            text = { Text("Movimientos") }
                        )
                        Tab(
                            selected = pestaña == 2,
                            onClick = { pestaña = 2 },
                            text = { Text("Niveles") }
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
                            colors = CardDefaults.cardColors(containerColor = colores.surface),
                            border = BorderStroke(1.dp, colores.outlineVariant)
                        ) {
                            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val mostrarSilo = maxWidth >= 280.dp && LocalDensity.current.fontScale <= 1.2f
                                    Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Alimento disponible", style = MaterialTheme.typography.titleMedium,
                                                color = colores.onSurfaceVariant)
                                            Text("${formatoNumero.format(datosSilo.nivelActual)} kg",
                                                style = MaterialTheme.typography.headlineLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colores.onSurface)
                                            Text("de ${formatoNumero.format(datosSilo.capacidadTotal)} kg de capacidad",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colores.onSurfaceVariant)
                                        }
                                        if (mostrarSilo) DibujoNivelSilo(
                                            progreso = progreso,
                                            modifier = Modifier.width(76.dp).height(136.dp)
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { progreso }, color = colores.primary,
                                    trackColor = colores.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth().height(10.dp)
                                        .clip(MaterialTheme.shapes.small)
                                )
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val etiquetaNivel: @Composable () -> Unit = {
                                        Text("${formatoNumero.format(proporcion * 100.0)} % de llenado",
                                            style = MaterialTheme.typography.bodyLarge)
                                    }
                                    val estado: @Composable () -> Unit = {
                                        Surface(color = fondoEstado, shape = MaterialTheme.shapes.small) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                if (datosSilo.estadoSilo != EstadoSilo.NORMAL) Icon(
                                                    Icons.Default.WarningAmber, contentDescription = null,
                                                    tint = textoSobreFondo, modifier = Modifier.size(18.dp))
                                                Text(textoEstado, style = MaterialTheme.typography.labelLarge,
                                                    color = textoSobreFondo)
                                            }
                                        }
                                    }
                                    if (maxWidth < 300.dp || LocalDensity.current.fontScale > 1.25f) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            etiquetaNivel()
                                            estado()
                                        }
                                    } else {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically) {
                                            etiquetaNivel()
                                            estado()
                                        }
                                    }
                                }
                                if (datosSilo.estadoSilo != EstadoSilo.NORMAL) Text(
                                    if (datosSilo.estadoSilo == EstadoSilo.CRITICO)
                                        "Se necesita reponer alimento con urgencia." else "Conviene programar una reposición.",
                                    style = MaterialTheme.typography.bodySmall, color = colorEstado
                                )
                            }
                        }
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, colores.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = colores.surface)
                        ) {
                            Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Spa, contentDescription = null, tint = colores.primary,
                                    modifier = Modifier.size(28.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Tipo de alimento", style = MaterialTheme.typography.bodyMedium,
                                        color = colores.onSurfaceVariant)
                                    Text(datosSilo.tipoAlimento?.takeIf { it.isNotBlank() } ?: "No informado",
                                        style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Consumo y disponibilidad", style = MaterialTheme.typography.titleMedium)
                            val consumo = estimacion.promedioDiario?.let { "${formatoNumero.format(it)} kg/día" }
                                ?: "Sin datos suficientes"
                            val dias = estimacion.diasRestantes?.let { "${formatoNumero.format(it)} días" }
                                ?: "Sin datos suficientes"
                            BoxWithConstraints(Modifier.fillMaxWidth()) {
                                if (maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DatoAlimentoCard("Consumo diario", consumo, Icons.Default.BarChart,
                                            Modifier.fillMaxWidth(), estimacion.promedioDiario != null)
                                        DatoAlimentoCard("Disponibilidad estimada", dias, Icons.Default.CalendarToday,
                                            Modifier.fillMaxWidth(), estimacion.diasRestantes != null)
                                    }
                                } else {
                                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        DatoAlimentoCard("Consumo diario", consumo, Icons.Default.BarChart,
                                            Modifier.weight(1f).fillMaxHeight(), estimacion.promedioDiario != null)
                                        DatoAlimentoCard("Disponibilidad estimada", dias, Icons.Default.CalendarToday,
                                            Modifier.weight(1f).fillMaxHeight(), estimacion.diasRestantes != null)
                                    }
                                }
                            }
                            Text(
                                if (estimacion.promedioDiario == null)
                                    "Para estimar el consumo y los días disponibles, se necesitan registros de consumo en cada uno de los últimos 7 días completos."
                                else "Estimado con los últimos 7 días completos. Puede variar según el consumo real.",
                                style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant
                            )
                        }
                    }
                    if (puedeRegistrarMovimiento) {
                        item {
                            Button(onClick = onRegistrarMovimiento,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                shape = MaterialTheme.shapes.small) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Registrar movimiento")
                            }
                        }
                    }
                    item {
                        OutlinedButton(onClick = onVerSeguimiento,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            shape = MaterialTheme.shapes.small) {
                            Text("Problemas y reposiciones")
                        }
                    }
                    item {
                        Text("Última actualización del nivel: ${datosSilo.fechaActualizacion.format(formatoFecha)}",
                            style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                    }
                } else if (pestaña == 1) {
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
                                        label = { Text(opcion.etiqueta) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = opcion.tipo?.let { estiloMovimiento(it).fondo } ?: colores.primaryContainer,
                                            selectedLabelColor = opcion.tipo?.let { estiloMovimiento(it).color } ?: colores.onPrimaryContainer
                                        )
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
                                    EtiquetaMovimiento(movimiento.tipoMovimiento)

                                    Text(
                                        text = "${if (esCarga) "+" else "−"}" +
                                                "${formatoNumero.format(movimiento.cantidad)} kg",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = estiloMovimiento(movimiento.tipoMovimiento).color
                                    )

                                    Text(
                                        text = movimiento.fecha.format(formatoFecha),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colores.onSurfaceVariant
                                    )

                                    movimiento.observaciones?.takeIf { it.isNotBlank() }?.let {
                                        Text("Observaciones: $it")
                                    }
                                    movimiento.idReposicion?.let { Text("Carga vinculada a reposición #$it") }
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
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Historial de niveles", style = MaterialTheme.typography.titleMedium)
                            Text("Consulta el nivel de alimento antes y después de cada movimiento.",
                                style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
                        }
                    }
                    item {
                        Surface(color = colores.primaryContainer, shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Último nivel guardado", style = MaterialTheme.typography.labelLarge,
                                    color = colores.onPrimaryContainer)
                                Text("${formatoNumero.format(datosSilo.nivelActual)} kg",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold, color = colores.onPrimaryContainer)
                                Text("Actualizado: ${datosSilo.fechaActualizacion.format(formatoFecha)}",
                                    style = MaterialTheme.typography.bodySmall, color = colores.onPrimaryContainer)
                            }
                        }
                    }
                    val ordenCronologico = compareBy<com.example.monitoreosilo.model.Movimiento> { it.fecha }
                        .thenBy { it.id }
                    val registrosNivel = movimientosSinFiltrar
                        .filter { it.idSilo == idSilo && it.nivelPosterior != null }
                        .sortedWith(if (nivelesMasRecientes) ordenCronologico.reversed() else ordenCronologico)
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Ordenar historial", style = MaterialTheme.typography.labelLarge,
                                color = colores.onSurfaceVariant)
                            Box(Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { menuOrdenNiveles = true },
                                    enabled = registrosNivel.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(if (nivelesMasRecientes) "Más recientes primero" else "Más antiguos primero",
                                        modifier = Modifier.weight(1f))
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                }
                                DropdownMenu(
                                    expanded = menuOrdenNiveles,
                                    onDismissRequest = { menuOrdenNiveles = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Más recientes primero") },
                                        onClick = { nivelesMasRecientes = true; menuOrdenNiveles = false }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Más antiguos primero") },
                                        onClick = { nivelesMasRecientes = false; menuOrdenNiveles = false }
                                    )
                                }
                            }
                        }
                    }
                    if (registrosNivel.isEmpty()) {
                        item {
                            Text("Todavía no hay cambios de nivel para mostrar.", style = MaterialTheme.typography.titleSmall)
                            Text("Los movimientos antiguos pueden no incluir cuánto alimento quedó. Puedes consultarlos en Movimientos.",
                                style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
                        }
                    } else {
                        item {
                            Text("${registrosNivel.size} registro(s)", style = MaterialTheme.typography.labelLarge,
                                color = colores.onSurfaceVariant)
                        }
                        val hoy = LocalDate.now()
                        val formatoHora = DateTimeFormatter.ofPattern("HH:mm")
                        registrosNivel.groupBy { it.fecha.toLocalDate() }.forEach { (dia, registrosDia) ->
                            item(key = "fecha_niveles_$dia") {
                                Text(
                                    when (dia) {
                                        hoy -> "Hoy · ${dia.format(formatoDia)}"
                                        hoy.minusDays(1) -> "Ayer · ${dia.format(formatoDia)}"
                                        else -> dia.format(formatoDia)
                                    },
                                    modifier = Modifier.padding(top = 8.dp),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            items(registrosDia, key = { "nivel_${it.id}" }) { movimiento ->
                                val esCarga = movimiento.tipoMovimiento == TipoMovimiento.CARGA
                                val descripcionCambio = when (movimiento.tipoMovimiento) {
                                    TipoMovimiento.CARGA -> "Se agregaron ${formatoNumero.format(movimiento.cantidad)} kg"
                                    TipoMovimiento.DESCARGA -> "Se retiraron ${formatoNumero.format(movimiento.cantidad)} kg"
                                    TipoMovimiento.CONSUMO -> "Se consumieron ${formatoNumero.format(movimiento.cantidad)} kg"
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = colores.surface),
                                    border = BorderStroke(1.dp, colores.outlineVariant)
                                ) {
                                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.Top) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                EtiquetaMovimiento(movimiento.tipoMovimiento)
                                                Text(descripcionCambio, style = MaterialTheme.typography.bodyMedium,
                                                    color = colores.onSurfaceVariant)
                                            }
                                            Text(movimiento.fecha.format(formatoHora),
                                                style = MaterialTheme.typography.labelLarge, color = colores.onSurfaceVariant)
                                        }
                                        HorizontalDivider(color = colores.outlineVariant)
                                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                                            val antes: @Composable () -> Unit = {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Nivel anterior", style = MaterialTheme.typography.bodyMedium,
                                                        color = colores.onSurfaceVariant)
                                                    Text(movimiento.nivelAnterior?.let { "${formatoNumero.format(it)} kg" } ?: "No registrado",
                                                        style = MaterialTheme.typography.titleMedium)
                                                }
                                            }
                                            val despues: @Composable () -> Unit = {
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text("Nivel posterior", style = MaterialTheme.typography.bodyMedium,
                                                        color = colores.onSurfaceVariant)
                                                    Text("${formatoNumero.format(checkNotNull(movimiento.nivelPosterior))} kg",
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = estiloMovimiento(movimiento.tipoMovimiento).color)
                                                }
                                            }
                                            if (maxWidth < 280.dp || LocalDensity.current.fontScale > 1.3f) {
                                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                                    antes()
                                                    despues()
                                                }
                                            } else {
                                                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                                    Column(Modifier.weight(1f)) { antes() }
                                                    Column(Modifier.weight(1f)) { despues() }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val sinNivel = movimientosSinFiltrar.count { it.idSilo == idSilo && it.nivelPosterior == null }
                        if (sinNivel > 0) item {
                            Text("Hay $sinNivel movimiento(s) antiguo(s) sin nivel registrado. Puedes verlos en Movimientos.",
                                style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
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


@Composable
private fun DatoAlimentoCard(
    titulo: String,
    valor: String,
    icono: ImageVector,
    modifier: Modifier = Modifier,
    tieneDatos: Boolean = true
) {
    val colores = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        border = BorderStroke(1.dp, colores.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = colores.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icono, contentDescription = null, tint = colores.onSurfaceVariant,
                modifier = Modifier.size(22.dp))
            Text(titulo, style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.heightIn(min = 40.dp), color = colores.onSurfaceVariant)
            Text(valor,
                style = if (tieneDatos) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyMedium,
                color = if (tieneDatos) colores.onSurface else colores.onSurfaceVariant)
        }
    }
}

/** Indicador decorativo del mismo nivel que muestra la barra. */
@Composable
private fun DibujoNivelSilo(progreso: Float, modifier: Modifier = Modifier) {
    val colores = MaterialTheme.colorScheme
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val linea = 2.dp.toPx()
        val cuerpo = Path().apply {
            moveTo(w * 0.13f, h * 0.22f)
            lineTo(w * 0.87f, h * 0.22f)
            lineTo(w * 0.87f, h * 0.66f)
            lineTo(w * 0.50f, h * 0.84f)
            lineTo(w * 0.13f, h * 0.66f)
            close()
        }
        val techo = Path().apply {
            moveTo(w * 0.13f, h * 0.22f)
            lineTo(w * 0.50f, h * 0.07f)
            lineTo(w * 0.87f, h * 0.22f)
            close()
        }
        drawPath(techo, colores.surfaceVariant)
        drawPath(cuerpo, colores.surfaceVariant.copy(alpha = 0.55f))
        val altoAlimento = h * 0.62f * progreso.coerceIn(0f, 1f)
        clipPath(cuerpo) {
            drawRect(color = colores.primary.copy(alpha = 0.8f),
                topLeft = Offset(0f, h * 0.84f - altoAlimento), size = Size(w, altoAlimento))
        }
        drawPath(techo, colores.outline, style = Stroke(width = linea))
        drawPath(cuerpo, colores.outline, style = Stroke(width = linea))
        drawLine(colores.outline, Offset(w * 0.20f, h * 0.70f), Offset(w * 0.20f, h * 0.97f), linea)
        drawLine(colores.outline, Offset(w * 0.80f, h * 0.70f), Offset(w * 0.80f, h * 0.97f), linea)
        drawLine(colores.outline, Offset(w * 0.50f, h * 0.84f), Offset(w * 0.50f, h * 0.94f), linea)
        for (i in 0..4) {
            val y = h * (0.29f + i * 0.07f)
            drawLine(colores.outline.copy(alpha = 0.5f), Offset(w * 0.14f, y), Offset(w * 0.25f, y), linea)
        }
    }
}

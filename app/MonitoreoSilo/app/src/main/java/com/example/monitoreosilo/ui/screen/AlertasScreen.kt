package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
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
    onSiloClick: (Long) -> Unit,
    puedeElegirGranja: Boolean = false,
    puedeMarcarLeida: Boolean = false,
    onSeleccionarGranja: (Long) -> Unit = {}
) {
    val granjas by viewModel.granjas.collectAsStateWithLifecycle()
    var menuGranjas by remember(idGranja) { mutableStateOf(false) }
    val seleccionarGranja by rememberUpdatedState(onSeleccionarGranja)
    val detalles by viewModel.detalles.collectAsStateWithLifecycle()
    val avisos = detalles.filter { it.idGranja == idGranja }
    val nombreGranja = granjas.firstOrNull { it.id == idGranja }?.nombre
        ?: avisos.firstOrNull()?.nombreGranja ?: "Granja #$idGranja"
    val alertas = avisos.map { it.alerta }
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Granja", style = MaterialTheme.typography.labelLarge)
                    if (puedeElegirGranja) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { menuGranjas = true },
                                enabled = granjas.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(nombreGranja, modifier = Modifier.weight(1f))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null
                                )
                            }
                            DropdownMenu(
                                expanded = menuGranjas,
                                onDismissRequest = { menuGranjas = false }
                            ) {
                                granjas.sortedBy { it.nombre }.forEach { granja ->
                                    DropdownMenuItem(
                                        text = { Text(granja.nombre) },
                                        onClick = {
                                            menuGranjas = false
                                            if (granja.id != idGranja) {
                                                seleccionarGranja(granja.id)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                        if (granjas.isEmpty()) {
                            Text(
                                text = "Actualiza para cargar las granjas disponibles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colores.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(nombreGranja, style = MaterialTheme.typography.titleMedium)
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
                            imageVector = Icons.Default.CheckCircleOutline,                            contentDescription = null,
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
                        text = "${alertas.size} aviso(s) · Más recientes primero",
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.onSurfaceVariant
                    )
                }

                items(
                    items = avisos,
                    key = { detalle -> detalle.alerta.id }
                ) { detalle ->
                    val alerta = detalle.alerta
                    AlertaCard(
                        nombreGranja = detalle.nombreGranja,
                        codigoSilo = detalle.codigoSilo,
                        alerta = alerta,
                        guardando = alerta.id in marcando,
                        puedeMarcarLeida = puedeMarcarLeida,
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
    nombreGranja: String,
    codigoSilo: String,
    alerta: Alerta,
    guardando: Boolean,
    puedeMarcarLeida: Boolean,
    onVerSilo: () -> Unit,
    onMarcarLeida: () -> Unit
) {
    val colores = MaterialTheme.colorScheme
    val escalaTexto = LocalDensity.current.fontScale
    val etiqueta = when (alerta.tipo) {
        EstadoSilo.CRITICO -> "Crítico"
        EstadoSilo.ADVERTENCIA -> "Advertencia"
        EstadoSilo.NORMAL -> "Nivel normal"
    }
    val fondoEstado = when (alerta.tipo) {
        EstadoSilo.CRITICO -> colores.errorContainer
        EstadoSilo.ADVERTENCIA -> colores.tertiaryContainer
        EstadoSilo.NORMAL -> colores.primaryContainer
    }
    val textoEstado = when (alerta.tipo) {
        EstadoSilo.CRITICO -> colores.onErrorContainer
        EstadoSilo.ADVERTENCIA -> colores.onTertiaryContainer
        EstadoSilo.NORMAL -> colores.onPrimaryContainer
    }
    val formatoFecha = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = colores.surface),
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = nombreGranja,
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                    Text(
                        text = codigoSilo,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Surface(
                    color = fondoEstado,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.width((112f * escalaTexto.coerceAtMost(1.5f)).dp)
                ) {
                    Text(
                        text = etiqueta,
                        textAlign = TextAlign.Center,
                        color = textoEstado,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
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

            HorizontalDivider(color = colores.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onVerSilo,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Text("Ver silo")
                }
                if (!alerta.leida && puedeMarcarLeida) {
                    TextButton(
                        onClick = onMarcarLeida,
                        enabled = !guardando,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        if (guardando) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(if (guardando) "Guardando…" else "Marcar leída")
                    }
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (alerta.leida) Icons.Default.CheckCircleOutline else Icons.Default.Notifications,
                            contentDescription = null,
                            tint = colores.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (alerta.leida) "Leída" else "Pendiente",
                            style = MaterialTheme.typography.labelLarge,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

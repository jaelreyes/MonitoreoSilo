package com.example.monitoreosilo.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.ui.viewmodel.ResumenViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ResumenScreen(
    viewModel: ResumenViewModel,
    idGranja: Long
) {
    val resumen by viewModel.resumen.collectAsStateWithLifecycle()
    val granjas by viewModel.granjas.collectAsStateWithLifecycle()
    val idGranjaSeleccionada by
    viewModel.idGranjaSeleccionada.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colores = MaterialTheme.colorScheme

    var menuGranjas by remember { mutableStateOf(false) }
    var menuSilos by remember { mutableStateOf(false) }

    var preparandoReporte by remember { mutableStateOf(false) }
    var guardandoReporte by remember { mutableStateOf(false) }

    var csvPendiente by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var uriUltimoReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var nombreUltimoReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var nombrePendiente by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var mensajeReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var errorReporte by rememberSaveable {
        mutableStateOf(false)
    }

    val crearDocumento = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val contenido = csvPendiente
        val nombreArchivo = nombrePendiente

        csvPendiente = null
        nombrePendiente = null

        if (uri == null) {
            errorReporte = false
            mensajeReporte = "Guardado cancelado."
        } else if (contenido == null) {
            errorReporte = true
            mensajeReporte =
                "No se encontró el contenido. Intenta nuevamente."
        } else {
            guardandoReporte = true

            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val salida = context.contentResolver
                            .openOutputStream(uri, "w")
                            ?: throw IllegalStateException(
                                "No se pudo abrir el archivo"
                            )

                        salida.bufferedWriter(Charsets.UTF_8).use {
                            it.write("\uFEFF")
                            it.write(contenido)
                        }
                    }

                    uriUltimoReporte = uri.toString()
                    nombreUltimoReporte = nombreArchivo
                    errorReporte = false
                    mensajeReporte = "Reporte guardado correctamente."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errorReporte = true
                    mensajeReporte =
                        "No se pudo guardar el reporte. " +
                                (e.message ?: "Intenta nuevamente.")
                } finally {
                    guardandoReporte = false
                }
            }
        }
    }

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
        targetValue = (resumen.porcentajeOcupacion / 100)
            .toFloat()
            .coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "Ocupación"
    )

    LaunchedEffect(viewModel, idGranja) {
        viewModel.iniciar(idGranja)
    }

    val granjaActual = granjas.firstOrNull {
        it.id == idGranjaSeleccionada
    }

    val nombreGranja = granjaActual?.nombre
        ?: idGranjaSeleccionada?.let { "Granja $it" }
        ?: "Seleccionar granja"

    val siloActual = resumen.silosDisponibles.firstOrNull {
        it.id == resumen.idSiloSeleccionado
    }

    val seleccionLista =
        resumen.idGranja == idGranjaSeleccionada &&
                idGranjaSeleccionada != null

    val ocupado =
        preparandoReporte ||
                guardandoReporte ||
                csvPendiente != null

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
                text = "Resumen y reportes",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )

            IconButton(
                onClick = { viewModel.actualizar() },
                enabled = !cargando &&
                        !ocupado &&
                        idGranjaSeleccionada != null
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar resumen"
                )
            }
        }

        Text(
            text = "Selecciona la granja y los silos que quieres consultar.",
            color = colores.onSurfaceVariant
        )

        Text(
            text = "Granja",
            style = MaterialTheme.typography.titleMedium
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { menuGranjas = true },
                enabled = granjas.isNotEmpty() && !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(nombreGranja)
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
                            menuSilos = false
                            mensajeReporte = null
                            viewModel.seleccionarGranja(granja.id)
                        }
                    )
                }
            }
        }

        if (granjas.isEmpty()) {
            Text(
                text = "Actualiza para cargar las granjas. " +
                        "Sin conexión se utilizan las guardadas.",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }

        Text(
            text = "Silos del reporte",
            style = MaterialTheme.typography.titleMedium
        )

        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { menuSilos = true },
                enabled = seleccionLista &&
                        resumen.silosDisponibles.isNotEmpty() &&
                        !cargando &&
                        !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (!seleccionLista) {
                        "Cargando selección…"
                    } else {
                        siloActual?.codigo ?: "Todos los silos"
                    }
                )
            }

            DropdownMenu(
                expanded = menuSilos,
                onDismissRequest = { menuSilos = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Todos los silos") },
                    onClick = {
                        menuSilos = false
                        mensajeReporte = null
                        viewModel.seleccionarSilo(null)
                    }
                )

                resumen.silosDisponibles.forEach { silo ->
                    DropdownMenuItem(
                        text = { Text(silo.codigo) },
                        onClick = {
                            menuSilos = false
                            mensajeReporte = null
                            viewModel.seleccionarSilo(silo.id)
                        }
                    )
                }
            }
        }

        Button(
            onClick = {
                val granjaExportar = resumen.idGranja

                if (granjaExportar != null) {
                    // Capturamos la selección antes de abrir el selector.
                    val siloExportar = resumen.idSiloSeleccionado
                    val etiquetaGranja = nombreGranja
                    val etiquetaSilo = siloActual?.codigo ?: "todos_los_silos"

                    preparandoReporte = true
                    mensajeReporte = null
                    errorReporte = false

                    scope.launch {
                        try {
                            csvPendiente = withContext(Dispatchers.IO) {
                                viewModel.generarReporteCsv(
                                    idGranja = granjaExportar,
                                    idSilo = siloExportar
                                )
                            }

                            val fecha = LocalDateTime.now().format(
                                DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                            )

                            val nombre = "reporte_" +
                                    nombreArchivoSeguro(etiquetaGranja) + "_" +
                                    nombreArchivoSeguro(etiquetaSilo) + "_" +
                                    fecha + ".csv"

                            nombrePendiente = nombre
                            crearDocumento.launch(nombre)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            csvPendiente = null
                            nombrePendiente = null
                            errorReporte = true
                            mensajeReporte =
                                "No se pudo preparar el reporte. " +
                                        (e.message ?: "Intenta nuevamente.")
                        } finally {
                            preparandoReporte = false
                        }
                    }
                }
            },
            enabled = seleccionLista &&
                    resumen.totalSilos > 0 &&
                    !cargando &&
                    !ocupado,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when {
                    preparandoReporte -> "Preparando reporte…"
                    guardandoReporte -> "Guardando reporte…"
                    csvPendiente != null -> "Elige dónde guardar…"
                    else -> "Guardar reporte CSV"
                }
            )
        }

        if (uriUltimoReporte != null) {
            OutlinedButton(
                onClick = {
                    val uriTexto = uriUltimoReporte

                    if (uriTexto != null) {
                        val abrir = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(uriTexto), "text/csv")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }

                        try {
                            context.startActivity(abrir)
                        } catch (e: ActivityNotFoundException) {
                            errorReporte = true
                            mensajeReporte =
                                "El reporte está guardado, pero no hay " +
                                        "una aplicación instalada para abrir CSV."
                        } catch (e: Exception) {
                            errorReporte = true
                            mensajeReporte =
                                "No se pudo abrir el reporte. " +
                                        "Guárdalo nuevamente e intenta abrirlo."
                        }
                    }
                },
                enabled = !ocupado,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Abrir último reporte")
            }

            nombreUltimoReporte?.let {
                Text(
                    text = "Último archivo: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
            }
        }

        Text(
            text = "El CSV incluye los niveles guardados de la selección " +
                    "y la fecha de actualización de cada silo.",
            style = MaterialTheme.typography.bodySmall,
            color = colores.onSurfaceVariant
        )

        AnimatedVisibility(visible = mensajeReporte != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (errorReporte) {
                    colores.errorContainer
                } else {
                    colores.secondaryContainer
                }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = mensajeReporte.orEmpty(),
                        color = if (errorReporte) {
                            colores.onErrorContainer
                        } else {
                            colores.onSecondaryContainer
                        }
                    )

                    TextButton(
                        onClick = { mensajeReporte = null }
                    ) {
                        Text("Cerrar aviso")
                    }
                }
            }
        }

        if (cargando) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        AnimatedVisibility(visible = error != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colores.errorContainer,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = error.orEmpty(),
                        color = colores.onErrorContainer
                    )

                    TextButton(
                        onClick = { viewModel.limpiarError() }
                    ) {
                        Text("Cerrar aviso")
                    }
                }
            }
        }

        if (!seleccionLista || resumen.totalSilos == 0) {
            Text(
                text = if (cargando || !seleccionLista) {
                    "Preparando el resumen…"
                } else {
                    "No hay datos de silos guardados para esta selección."
                },
                color = colores.onSurfaceVariant
            )
        } else {
            Text(
                text = "$nombreGranja · " +
                        (siloActual?.codigo ?: "Todos los silos"),
                style = MaterialTheme.typography.titleMedium
            )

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
                                "de la capacidad seleccionada",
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
                text = "${resumen.totalSilos} silo(s) en el resumen",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                        "de la selección dentro del período.",
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = "Resumen calculado con los datos del teléfono. " +
                        "Los totales pueden estar incompletos " +
                        "si falta sincronizar.",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }
    }
}

private fun nombreArchivoSeguro(texto: String): String {
    return texto
        .trim()
        .replace(Regex("[^\\p{L}\\p{N}_-]+"), "_")
        .take(60)
        .ifBlank { "seleccion" }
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
package com.example.monitoreosilo.ui.screen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import java.io.File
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
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val colores = MaterialTheme.colorScheme

    var pestaña by rememberSaveable { mutableStateOf(0) }
    var menuGranjas by remember { mutableStateOf(false) }
    var menuSilos by remember { mutableStateOf(false) }
    var preparando by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    var archivoPendiente by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var nombrePendiente by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var uriUltimoReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var nombreUltimoReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var mensajeReporte by rememberSaveable {
        mutableStateOf<String?>(null)
    }
    var errorReporte by rememberSaveable {
        mutableStateOf(false)
    }

    val crearDocumento = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val ruta = archivoPendiente
        val nombre = nombrePendiente

        archivoPendiente = null
        nombrePendiente = null

        if (uri == null) {
            ruta?.let { File(it).delete() }
            errorReporte = false
            mensajeReporte = "Guardado cancelado."
        } else if (ruta == null) {
            errorReporte = true
            mensajeReporte = "No se encontró el reporte. Prepáralo nuevamente."
        } else {
            guardando = true

            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val archivo = File(ruta)

                        check(archivo.exists()) {
                            "El reporte temporal ya no está disponible."
                        }

                        val salida = appContext.contentResolver
                            .openOutputStream(uri, "w")
                            ?: error("No se pudo abrir el documento.")

                        salida.use { destino ->
                            archivo.inputStream().use { origen ->
                                origen.copyTo(destino)
                            }
                        }
                    }

                    uriUltimoReporte = uri.toString()
                    nombreUltimoReporte = nombre
                    errorReporte = false
                    mensajeReporte = "Reporte PDF guardado correctamente."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    errorReporte = true
                    mensajeReporte = "No se pudo guardar el PDF. " +
                            (e.message ?: "Intenta nuevamente.")
                } finally {
                    File(ruta).delete()
                    guardando = false
                }
            }
        }
    }

    val numero = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }
    }

    val fecha = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    }

    val progreso by animateFloatAsState(
        targetValue = (resumen.porcentajeOcupacion / 100)
            .toFloat()
            .coerceIn(0f, 1f),
        animationSpec = tween(500),
        label = "Ocupación del resumen"
    )

    LaunchedEffect(viewModel, idGranja) {
        viewModel.iniciar(idGranja)
    }

    val nombreGranja = granjas.firstOrNull {
        it.id == idGranjaSeleccionada
    }?.nombre ?: idGranjaSeleccionada?.let {
        "Granja $it"
    } ?: "Seleccionar granja"

    val siloActual = resumen.silosDisponibles.firstOrNull {
        it.id == resumen.idSiloSeleccionado
    }

    val seleccionLista = idGranjaSeleccionada != null &&
            resumen.idGranja == idGranjaSeleccionada

    val ocupado = preparando || guardando || archivoPendiente != null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        contentDescription = "Actualizar datos",
                        tint = colores.primary
                    )
                }
            }

            Text(
                text = "Elige la granja y los silos que quieres consultar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Granja",
                    style = MaterialTheme.typography.labelLarge
                )

                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuGranjas = true },
                        enabled = granjas.isNotEmpty() &&
                                !cargando && !ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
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
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Silos",
                    style = MaterialTheme.typography.labelLarge
                )

                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuSilos = true },
                        enabled = seleccionLista &&
                                resumen.silosDisponibles.isNotEmpty() &&
                                !cargando && !ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            if (seleccionLista) {
                                siloActual?.codigo ?: "Todos los silos"
                            } else {
                                "Cargando selección…"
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
            }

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
                    text = { Text("Reportes") }
                )
            }

            if (cargando) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (error != null) {
                AvisoSincronizacion(
                    mensaje = error,
                    cargando = cargando,
                    onReintentar = { viewModel.actualizar() },
                    onCerrar = { viewModel.limpiarError() }
                )
            }

            if (pestaña == 0) {
                if (!seleccionLista || resumen.totalSilos == 0) {
                    Text(
                        text = if (cargando || !seleccionLista) {
                            "Preparando resumen…"
                        } else {
                            "No hay silos guardados para esta selección."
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
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Alimento disponible",
                                color = colores.onPrimaryContainer
                            )

                            Text(
                                text = "${numero.format(resumen.alimentoDisponible)} kg",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colores.onPrimaryContainer
                            )

                            LinearProgressIndicator(
                                progress = { progreso },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(MaterialTheme.shapes.small),
                                color = colores.primary,
                                trackColor = colores.surface
                            )

                            Text(
                                text = "${numero.format(resumen.porcentajeOcupacion)}% " +
                                        "de ${numero.format(resumen.capacidadTotal)} kg",
                                color = colores.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = "${resumen.totalSilos} silo(s) seleccionados",
                        style = MaterialTheme.typography.labelLarge,
                        color = colores.onSurfaceVariant
                    )

                    IndicadorResumen(
                        titulo = "Silos críticos",
                        valor = resumen.silosCriticos.toString(),
                        destacar = resumen.silosCriticos > 0
                    )

                    IndicadorResumen(
                        titulo = "Silos en advertencia",
                        valor = resumen.silosAdvertencia.toString()
                    )

                    Text(
                        text = "Últimos siete días",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "${resumen.fechaCorte.minusDays(7).format(fecha)}\n" +
                                resumen.fechaCorte.format(fecha),
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )

                    IndicadorResumen(
                        titulo = "Cargas",
                        valor = "${numero.format(resumen.cargas7Dias)} kg"
                    )

                    IndicadorResumen(
                        titulo = "Descargas",
                        valor = "${numero.format(resumen.descargas7Dias)} kg"
                    )

                    IndicadorResumen(
                        titulo = "Consumo",
                        valor = "${numero.format(resumen.consumo7Dias)} kg"
                    )

                    Text(
                        text = "${resumen.movimientos7Dias} movimientos registrados.",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Text(
                        text = "Datos guardados en el teléfono. " +
                                "Actualiza para consultar los últimos cambios.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    text = "Reporte PDF",
                    style = MaterialTheme.typography.titleLarge
                )

                Text(
                    text = "$nombreGranja · " +
                            (siloActual?.codigo ?: "Todos los silos"),
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Incluye existencias, estado y actualización " +
                            "de cada silo, y los totales de movimientos " +
                            "de los últimos siete días.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )

                Button(
                    onClick = {
                        // Copia estable de la selección para este reporte.
                        val copiaResumen = resumen
                        val copiaNombre = nombreGranja

                        preparando = true
                        mensajeReporte = null
                        errorReporte = false

                        scope.launch {
                            var temporal: File? = null

                            try {
                                val archivo = withContext(Dispatchers.IO) {
                                    val nuevo = File.createTempFile(
                                        "reporte_silos_",
                                        ".pdf",
                                        appContext.cacheDir
                                    )

                                    temporal = nuevo

                                    nuevo.outputStream().use { salida ->
                                        GeneradorReportePdf.escribir(
                                            salida = salida,
                                            nombreGranja = copiaNombre,
                                            resumen = copiaResumen
                                        )
                                    }

                                    nuevo
                                }

                                val marcaFecha = LocalDateTime.now().format(
                                    DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
                                )

                                val seleccion = copiaResumen.idSiloSeleccionado
                                    ?.let { "silo_$it" }
                                    ?: "todos"

                                val nombre = "reporte_granja_" +
                                        "${copiaResumen.idGranja}_" +
                                        "${seleccion}_$marcaFecha.pdf"

                                archivoPendiente = archivo.absolutePath
                                nombrePendiente = nombre
                                crearDocumento.launch(nombre)
                            } catch (e: CancellationException) {
                                temporal?.delete()
                                archivoPendiente = null
                                nombrePendiente = null
                                throw e
                            } catch (e: Exception) {
                                temporal?.delete()
                                archivoPendiente = null
                                nombrePendiente = null
                                errorReporte = true
                                mensajeReporte = "No se pudo preparar el PDF. " +
                                        (e.message ?: "Intenta nuevamente.")
                            } finally {
                                preparando = false
                            }
                        }
                    },
                    enabled = seleccionLista &&
                            resumen.totalSilos > 0 &&
                            !cargando && !ocupado,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        when {
                            preparando -> "Preparando PDF…"
                            guardando -> "Guardando PDF…"
                            archivoPendiente != null -> "Elige dónde guardar…"
                            else -> "Guardar reporte PDF"
                        }
                    )
                }

                if (uriUltimoReporte != null) {
                    OutlinedButton(
                        onClick = {
                            val uri = uriUltimoReporte

                            if (uri != null) {
                                val abrir = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(
                                        Uri.parse(uri),
                                        "application/pdf"
                                    )
                                    addFlags(
                                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    )
                                }

                                try {
                                    context.startActivity(abrir)
                                } catch (e: ActivityNotFoundException) {
                                    errorReporte = true
                                    mensajeReporte = "El PDF está guardado, " +
                                            "pero necesitas una aplicación para abrirlo."
                                } catch (e: Exception) {
                                    errorReporte = true
                                    mensajeReporte = "No se pudo abrir el PDF. " +
                                            "Prueba desde la carpeta donde lo guardaste."
                                }
                            }
                        },
                        enabled = !ocupado,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text("Abrir último reporte")
                    }

                    nombreUltimoReporte?.let { nombre ->
                        Text(
                            text = "Último archivo: $nombre",
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "Actualiza antes de exportar. " +
                            "Puedes elegir dónde guardar el documento.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )

                if (mensajeReporte != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = if (errorReporte) {
                            colores.errorContainer
                        } else {
                            colores.primaryContainer
                        }
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = mensajeReporte.orEmpty(),
                                color = if (errorReporte) {
                                    colores.onErrorContainer
                                } else {
                                    colores.onPrimaryContainer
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
            }
        }
    }
}

@Composable
private fun IndicadorResumen(
    titulo: String,
    valor: String,
    destacar: Boolean = false
) {
    val colores = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colores.surface
        ),
        border = BorderStroke(1.dp, colores.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )

            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge,
                color = if (destacar) colores.error else colores.primary
            )
        }
    }
}
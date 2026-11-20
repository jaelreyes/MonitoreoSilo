
package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SilosScreen(
    viewModel: SiloListViewModel,
    idGranja: Long,
    onSiloClick: (Long) -> Unit,
    granjas: List<Granja> = emptyList(),
    puedeElegirGranja: Boolean = false,
    onSeleccionarGranja: (Long) -> Unit = {},
    errorGranjas: String? = null,
    cargandoGranjas: Boolean = false,
    onActualizarGranjas: () -> Unit = {},
    onCerrarErrorGranjas: () -> Unit = {},

    // Administración: solo JEFATURA
    puedeAdministrarSilos: Boolean = false,
    onCrearSilo: () -> Unit = {},
    onEditarSilo: (Long) -> Unit = {},
    onEliminarSilo: (Long) -> Unit = {}
) {
    val guardados by viewModel.silos.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val ultima by viewModel.ultimaSincronizacion.collectAsStateWithLifecycle()

    var busqueda by rememberSaveable(idGranja) {
        mutableStateOf("")
    }

    var estado by rememberSaveable(idGranja) {
        mutableStateOf("TODOS")
    }

    var menuGranjas by remember(idGranja) {
        mutableStateOf(false)
    }

    // Silo seleccionado para confirmar eliminación
    var siloParaEliminar by remember {
        mutableStateOf<Silo?>(null)
    }

    val configuracion = LocalConfiguration.current
    val horizontal =
        configuracion.screenWidthDp > configuracion.screenHeightDp

    val escala = LocalDensity.current.fontScale

    val estadoLista = key(horizontal) {
        rememberLazyGridState()
    }

    val colores = MaterialTheme.colorScheme

    val nombreGranja = granjas
        .firstOrNull { it.id == idGranja }
        ?.nombre ?: "Granja #$idGranja"

    val deGranja = guardados.filter {
        it.idGranja == idGranja
    }

    val visibles = deGranja.filter {
        it.codigo.contains(
            busqueda.trim(),
            ignoreCase = true
        ) &&
                (
                        estado == "TODOS" ||
                                it.estadoSilo.name == estado
                        )
    }

    val filtroActivo =
        busqueda.isNotBlank() || estado != "TODOS"

    LaunchedEffect(viewModel, idGranja) {
        viewModel.cargarSilos(idGranja)
    }

    // Encabezado
    val titulo: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Silos",
                    style = MaterialTheme.typography.headlineSmall
                )

                if (puedeAdministrarSilos) {
                    Text(
                        text = "Administra los silos de la granja",
                        style = MaterialTheme.typography.bodySmall,
                        color = colores.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = {
                    viewModel.cargarSilos(idGranja)
                    onActualizarGranjas()
                },
                enabled = !cargando && !cargandoGranjas
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Actualizar datos",
                    tint = colores.primary
                )
            }
        }
    }

    // Selector de granja
    val selector: @Composable () -> Unit = {
        if (puedeElegirGranja) {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        menuGranjas = true
                    },
                    enabled = granjas.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = nombreGranja,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null
                    )
                }

                DropdownMenu(
                    expanded = menuGranjas,
                    onDismissRequest = {
                        menuGranjas = false
                    }
                ) {
                    granjas
                        .sortedBy { it.nombre }
                        .forEach { granja ->
                            DropdownMenuItem(
                                text = {
                                    Text(granja.nombre)
                                },
                                onClick = {
                                    menuGranjas = false

                                    if (granja.id != idGranja) {
                                        onSeleccionarGranja(
                                            granja.id
                                        )
                                    }
                                }
                            )
                        }
                }
            }
        } else {
            Text(
                text = nombreGranja,
                style = MaterialTheme.typography.titleMedium,
                color = colores.onSurfaceVariant
            )
        }
    }

    // Búsqueda
    val buscar: @Composable () -> Unit = {
        OutlinedTextField(
            value = busqueda,
            onValueChange = {
                busqueda = it
            },
            placeholder = {
                Text("Buscar silo")
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (busqueda.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            busqueda = ""
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Borrar búsqueda"
                        )
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        )
    }

    // Filtros
    val filtros: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "TODOS" to "Todos",
                "CRITICO" to "Crítico",
                "ADVERTENCIA" to "Advertencia",
                "NORMAL" to "Normal"
            ).forEach { (clave, etiqueta) ->
                FilterChip(
                    selected = estado == clave,
                    onClick = {
                        estado = clave
                    },
                    label = {
                        Text(etiqueta)
                    }
                )
            }
        }
    }

    // Botón de creación exclusivo de JEFATURA
    val botonCrear: @Composable () -> Unit = {
        if (puedeAdministrarSilos) {
            Button(
                onClick = onCrearSilo,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null
                )

                Spacer(
                    modifier = Modifier.width(8.dp)
                )

                Text("Crear nuevo silo")
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val dosColumnas =
            maxWidth >= 600.dp && escala <= 1.3f

        LazyVerticalGrid(
            columns = GridCells.Fixed(
                if (dosColumnas) 2 else 1
            ),
            state = estadoLista,
            modifier = Modifier
                .widthIn(max = 1000.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = 20.dp,
                vertical = if (horizontal) 10.dp else 20.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            // Cabecera de la lista
            item(
                span = {
                    GridItemSpan(maxLineSpan)
                }
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (dosColumnas) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f)
                            ) {
                                titulo()
                            }

                            Box(
                                modifier = Modifier.weight(1f)
                            ) {
                                selector()
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f)
                            ) {
                                buscar()
                            }

                            Box(
                                modifier = Modifier.weight(1f)
                            ) {
                                filtros()
                            }
                        }
                    } else {
                        titulo()
                        selector()
                        buscar()
                        filtros()
                    }

                    botonCrear()

                    val fecha = ultima?.format(
                        DateTimeFormatter.ofPattern(
                            "dd/MM HH:mm"
                        )
                    )

                    val sincronizacion = when {
                        cargando ->
                            "Actualizando…"

                        error != null ->
                            "Actualización incompleta · datos guardados"

                        fecha != null ->
                            "Sincronizado: $fecha"

                        else ->
                            "Datos guardados en el teléfono"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = sincronizacion,
                            style = MaterialTheme.typography.bodySmall,
                            color = colores.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = if (filtroActivo) {
                                "${visibles.size} de ${deGranja.size} silos"
                            } else {
                                "${visibles.size} silos"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = colores.onSurfaceVariant
                        )
                    }
                }
            }

            // Error al cargar granjas
            if (errorGranjas != null) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    }
                ) {
                    AvisoSincronizacion(
                        mensaje = errorGranjas,
                        cargando = cargandoGranjas,
                        onReintentar = onActualizarGranjas,
                        onCerrar = onCerrarErrorGranjas
                    )
                }
            }

            // Error al cargar silos
            if (error != null) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    }
                ) {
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

            // Indicador de carga
            if (cargando) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    }
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Estado vacío
            if (visibles.isEmpty()) {
                item(
                    span = {
                        GridItemSpan(maxLineSpan)
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = when {
                                cargando ->
                                    "Cargando silos…"

                                filtroActivo && deGranja.isNotEmpty() ->
                                    "No hay coincidencias"

                                else ->
                                    "No hay silos guardados para esta granja."
                            },
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (filtroActivo) {
                            TextButton(
                                onClick = {
                                    busqueda = ""
                                    estado = "TODOS"
                                }
                            ) {
                                Text("Limpiar filtros")
                            }
                        }
                    }
                }
            }

            // Tarjetas de silos
            items(
                items = visibles,
                key = {
                    it.id
                }
            ) { silo ->
                SiloCard(
                    silo = silo,
                    onClick = {
                        onSiloClick(silo.id)
                    },
                    compacto = horizontal,
                    puedeAdministrar = puedeAdministrarSilos,
                    onEditar = {
                        onEditarSilo(silo.id)
                    },
                    onEliminar = {
                        siloParaEliminar = silo
                    }
                )
            }
        }
    }

    // Confirmación de eliminación
    if (puedeAdministrarSilos) {
        siloParaEliminar?.let { silo ->
            AlertDialog(
                onDismissRequest = {
                    siloParaEliminar = null
                },
                title = {
                    Text("Eliminar silo")
                },
                text = {
                    Text(
                        "¿Estás seguro de que deseas eliminar " +
                                "el silo ${silo.codigo}?\n\n" +
                                "Esta acción no se puede deshacer. " +
                                "Si el silo tiene registros relacionados, " +
                                "el servidor podría impedir su eliminación."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            siloParaEliminar = null
                            onEliminarSilo(silo.id)
                        }
                    ) {
                        Text(
                            text = "Eliminar",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            siloParaEliminar = null
                        }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }
    }
}

@Composable
private fun SiloCard(
    silo: Silo,
    onClick: () -> Unit,
    compacto: Boolean = false,
    puedeAdministrar: Boolean = false,
    onEditar: () -> Unit = {},
    onEliminar: () -> Unit = {}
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
        animationSpec = tween(
            durationMillis = 500
        ),
        label = "Nivel del silo ${silo.id}"
    )

    val formatoNumero = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }
    }

    val formatoFecha = remember {
        DateTimeFormatter.ofPattern(
            "dd/MM/yyyy HH:mm"
        )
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
            modifier = Modifier.padding(
                if (compacto) 14.dp else 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(
                if (compacto) 8.dp else 12.dp
            )
        ) {

            // Código y acceso al detalle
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

            // Estado y porcentaje
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = fondoEstado,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.weight(
                        1f,
                        fill = false
                    )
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

                Spacer(
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = "$porcentaje%",
                    style = MaterialTheme.typography.titleLarge,
                    color = colorEstado
                )
            }

            // Barra de nivel
            LinearProgressIndicator(
                progress = {
                    progresoAnimado
                },
                color = colorEstado,
                trackColor = colores.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(
                        MaterialTheme.shapes.small
                    )
            )

            // Cantidad disponible
            Text(
                text = "${formatoNumero.format(silo.nivelActual)} kg disponibles",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant
            )

            // Última actualización
            Text(
                text = "Última actualización: " +
                        silo.fechaActualizacion.format(
                            formatoFecha
                        ),
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )

            // Acciones exclusivas de JEFATURA
            if (puedeAdministrar) {
                HorizontalDivider(
                    color = colores.outlineVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditar,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 10.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(
                            modifier = Modifier.width(6.dp)
                        )

                        Text("Editar")
                    }

                    OutlinedButton(
                        onClick = onEliminar,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = colores.error
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = colores.error
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 8.dp,
                            vertical = 10.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(
                            modifier = Modifier.width(6.dp)
                        )

                        Text("Eliminar")
                    }
                }
            }
        }
    }
}

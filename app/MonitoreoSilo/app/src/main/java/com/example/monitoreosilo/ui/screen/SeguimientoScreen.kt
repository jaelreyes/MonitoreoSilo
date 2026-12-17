package com.example.monitoreosilo.ui.screen

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.monitoreosilo.model.cantidadPendiente
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.ui.viewmodel.SeguimientoViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun SeguimientoScreen(
    viewModel: SeguimientoViewModel,
    idSilo: Long,
    rol: RolUsuario,
    onRegistrarRecepcion: ((Long) -> Unit)? = null
) {
    val encabezado by viewModel.encabezado.collectAsStateWithLifecycle()
    val casos by viewModel.casos.collectAsStateWithLifecycle()
    val ocupado by viewModel.ocupado.collectAsStateWithLifecycle()
    val campos by viewModel.campos.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

    var pestana by rememberSaveable(idSilo, rol) {
        mutableStateOf(if (rol == RolUsuario.SUPERVISOR) 1 else 0)
    }
    var soloActivos by rememberSaveable(idSilo) { mutableStateOf(true) }
    var creando by rememberSaveable(idSilo) { mutableStateOf(false) }
    var cantidadTexto by rememberSaveable(idSilo) { mutableStateOf("") }
    var descripcion by rememberSaveable(idSilo) { mutableStateOf("") }
    var idCerrar by rememberSaveable(idSilo) { mutableStateOf<Long?>(null) }
    var respuesta by rememberSaveable(idSilo) { mutableStateOf("") }
    var fechaTexto by rememberSaveable(idSilo) {
        mutableStateOf(
            LocalDateTime.now().plusDays(1).withHour(9).withMinute(0)
                .withSecond(0).withNano(0).toString()
        )
    }

    val problemas = pestana == 0
    val tipoActual = if (problemas) "INCIDENCIA" else "REPOSICION"
    val puedeCrear = if (problemas) rol.revisaAlertas else rol == RolUsuario.SUPERVISOR
    val registros = casos.filter { it.idSilo == idSilo && it.tipo == tipoActual }
    val activos = registros.count { it.estado == "PENDIENTE" || it.estado == "PROGRAMADA" }
    val visibles = registros.filter {
        !soloActivos || it.estado == "PENDIENTE" || it.estado == "PROGRAMADA"
    }.sortedWith(compareByDescending<com.example.monitoreosilo.model.SeguimientoSilo> { it.fecha }.thenByDescending { it.id })
    val numero = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL")).apply { maximumFractionDigits = 3 } }
    val formato = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm") }
    val fecha = LocalDateTime.parse(fechaTexto)
    val colores = MaterialTheme.colorScheme
    val context = LocalContext.current

    LaunchedEffect(viewModel, idSilo) { viewModel.cargar(idSilo) }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            creando = false
            idCerrar = null
            descripcion = ""
            cantidadTexto = ""
            respuesta = ""
        }
    }

    fun seleccionarPestana(nueva: Int) {
        if (ocupado || nueva == pestana) return
        pestana = nueva
        creando = false
        idCerrar = null
        descripcion = ""
        cantidadTexto = ""
        respuesta = ""
        viewModel.limpiarMensaje()
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 760.dp).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Problemas y reposiciones", style = MaterialTheme.typography.headlineSmall)
                        Text(encabezado.ifBlank { "Silo #$idSilo" }, color = colores.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.cargar(idSilo) }, enabled = !ocupado) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar seguimiento")
                    }
                }
            }
            item {
                TabRow(selectedTabIndex = pestana, containerColor = colores.background) {
                    Tab(
                        selected = problemas, enabled = !ocupado,
                        onClick = { seleccionarPestana(0) },
                        text = { Text("Problemas del silo") }
                    )
                    Tab(
                        selected = !problemas, enabled = !ocupado,
                        onClick = { seleccionarPestana(1) },
                        text = { Text("Reposiciones") }
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (problemas) "Revisión y soluciones" else "Entregas de alimento",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        when {
                            problemas && rol == RolUsuario.OPERARIO ->
                                "Reporta lo ocurrido y revisa la solución del supervisor."
                            problemas && rol == RolUsuario.SUPERVISOR ->
                                "Revisa los reportes pendientes y registra su solución."
                            problemas ->
                                "Consulta los problemas reportados y las soluciones registradas por el supervisor."
                            rol == RolUsuario.SUPERVISOR ->
                                "Programa los kilos y la llegada. Sigue el avance de cada entrega."
                            rol == RolUsuario.OPERARIO ->
                                "Busca la entrega y registra los kilos que llegaron, aunque sea una parte."
                            else ->
                                "Consulta las entregas programadas, recibidas o canceladas de este silo."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colores.onSurfaceVariant
                    )
                    if (rol == RolUsuario.JEFATURA) Text("Vista de consulta", style = MaterialTheme.typography.labelLarge,
                        color = colores.primary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DatoSeguimiento(if (problemas) "Pendientes" else "En curso", activos.toString(),
                            colores.primary, colores.primaryContainer, Modifier.weight(1f))
                        DatoSeguimiento("Finalizados", (registros.size - activos).toString(),
                            colores.onSurfaceVariant, colores.surfaceVariant, Modifier.weight(1f))
                    }
                    if (!problemas) Text("El nivel del silo aumenta al registrar la carga recibida.",
                        style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                }
            }
            if (ocupado) item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            error?.takeIf { campos.primero == null }?.let { texto ->
                item {
                    Surface(color = colores.errorContainer, shape = MaterialTheme.shapes.small) {
                        Text(texto, Modifier.padding(14.dp), color = colores.onErrorContainer)
                    }
                }
            }
            mensaje?.let { texto ->
                item { Text(texto, color = colores.primary, style = MaterialTheme.typography.bodyMedium) }
            }
            if (puedeCrear && !creando) item {
                Button(
                    onClick = {
                        viewModel.limpiarMensaje()
                        descripcion = ""
                        cantidadTexto = ""
                        idCerrar = null
                        creando = true
                    },
                    enabled = !ocupado,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(if (problemas) "Reportar un problema" else "Programar llegada de alimento") }
            }
            if (creando && puedeCrear) item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, colores.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = colores.surface)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            if (problemas) "Describe el problema" else "Programar reposición",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (!problemas) OutlinedTextField(
                            value = cantidadTexto,
                            onValueChange = { cantidadTexto = it; viewModel.corregir(campos.copy(cantidad = null)) },
                            enabled = !ocupado,
                            label = { Text("Cantidad a reponer") },
                            placeholder = { Text("Ejemplo: 1000") },
                            suffix = { Text("kg") },
                            isError = campos.cantidad != null,
                            trailingIcon = if (campos.cantidad != null) { { Icon(Icons.Default.ErrorOutline, "Error") } } else null,
                            supportingText = { Text(campos.cantidad ?: "Cantidad total que se espera recibir en esta entrega.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = descripcion,
                            onValueChange = { descripcion = it; viewModel.corregir(campos.copy(descripcion = null)) },
                            enabled = !ocupado,
                            label = { Text(if (problemas) "¿Qué ocurrió?" else "Detalle de la entrega") },
                            placeholder = {
                                Text(if (problemas) "Ej.: La tapa no cierra correctamente." else "Ej.: Entrega de alimento de engorda.")
                            },
                            isError = campos.descripcion != null,
                            trailingIcon = if (campos.descripcion != null) { { Icon(Icons.Default.ErrorOutline, "Error") } } else null,
                            supportingText = { Text(campos.descripcion ?: "${descripcion.length}/500") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!problemas) {
                            OutlinedButton(
                                onClick = {
                                    DatePickerDialog(context, { _, anio, mes, dia ->
                                        TimePickerDialog(context, { _, hora, minuto ->
                                            viewModel.corregir(campos.copy(fecha = null))
                                            fechaTexto = LocalDateTime.of(anio, mes + 1, dia, hora, minuto).toString()
                                        }, fecha.hour, fecha.minute, true).show()
                                    }, fecha.year, fecha.monthValue - 1, fecha.dayOfMonth).show()
                                },
                                enabled = !ocupado,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (campos.fecha != null) Icon(Icons.Default.ErrorOutline, "Error", tint = colores.error)
                                Text("Llegada prevista: ${fecha.format(formato)}")
                            }
                            Text(campos.fecha ?: "Selecciona una fecha y hora futuras.", style = MaterialTheme.typography.bodySmall,
                                color = if (campos.fecha != null) colores.error else colores.onSurfaceVariant)
                        }
                        Button(
                            onClick = { viewModel.crear(tipoActual, descripcion, if (problemas) null else fechaTexto, cantidadTexto) },
                            enabled = !ocupado, modifier = Modifier.fillMaxWidth()
                        ) { Text(if (problemas) "Enviar reporte" else "Guardar programación") }
                        TextButton(onClick = { creando = false; viewModel.limpiarMensaje() }, enabled = !ocupado) { Text("Cancelar") }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = soloActivos, enabled = !ocupado,
                        onClick = { soloActivos = true },
                        label = { Text("${if (problemas) "Pendientes" else "En curso"} ($activos)") }
                    )
                    FilterChip(
                        selected = !soloActivos, enabled = !ocupado,
                        onClick = { soloActivos = false },
                        label = { Text("Todos (${registros.size})") }
                    )
                }
            }
            if (visibles.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        when {
                            ocupado -> "Cargando registros…"
                            problemas && soloActivos -> "No hay problemas pendientes."
                            problemas -> "Todavía no hay problemas reportados."
                            soloActivos -> "No hay entregas programadas pendientes."
                            else -> "Todavía no hay reposiciones registradas."
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        if (soloActivos) "Selecciona Todos para consultar también los registros finalizados." else
                            "Los registros de este silo aparecerán aquí.",
                        style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant
                    )
                }
            }
            items(visibles, key = { it.id }) { caso ->
                val abierto = caso.estado == "PENDIENTE" || caso.estado == "PROGRAMADA"
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, colores.outlineVariant),
                    colors = CardDefaults.cardColors(containerColor = colores.surface)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val parcial = caso.estado == "PROGRAMADA" && (caso.cantidadRecibida ?: 0.0) > 0
                        EstadoSeguimiento(caso.estado, parcial)
                        Text(encabezado.ifBlank { "Silo #$idSilo" },
                            style = MaterialTheme.typography.labelMedium, color = colores.onSurfaceVariant)
                        Text(caso.descripcion, style = MaterialTheme.typography.titleMedium)
                        if (caso.tipo == "REPOSICION") caso.fechaProgramada?.let {
                            Text("Llegada prevista · ${it.format(formato)}", style = MaterialTheme.typography.bodyMedium,
                                color = colores.onSurfaceVariant)
                        }
                        if (caso.tipo == "REPOSICION") {
                            val programada = caso.cantidadProgramada
                            if (programada != null && programada.isFinite() && programada > 0) {
                                Text("Cantidad programada", style = MaterialTheme.typography.bodyMedium,
                                    color = colores.onSurfaceVariant)
                                Text("${numero.format(programada)} kg", style = MaterialTheme.typography.headlineSmall)
                                val recibido = caso.cantidadRecibida?.let { "${numero.format(it)} kg" } ?: "No registrado"
                                val pendiente = caso.cantidadPendiente()?.let { "${numero.format(it)} kg" } ?: "No registrado"
                                val carga = estiloMovimiento(com.example.monitoreosilo.model.TipoMovimiento.CARGA)
                                val resto = estiloMovimiento(com.example.monitoreosilo.model.TipoMovimiento.DESCARGA)
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    val compacto = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f
                                    if (compacto) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DatoSeguimiento("Recibido", recibido, carga.color, carga.fondo, Modifier.fillMaxWidth())
                                        DatoSeguimiento(if (caso.estado == "CANCELADA") "No recibido" else "Por recibir",
                                            pendiente, resto.color, resto.fondo, Modifier.fillMaxWidth())
                                    } else Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DatoSeguimiento("Recibido", recibido, carga.color, carga.fondo, Modifier.weight(1f))
                                        DatoSeguimiento(if (caso.estado == "CANCELADA") "No recibido" else "Por recibir",
                                            pendiente, resto.color, resto.fondo, Modifier.weight(1f))
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ((caso.cantidadRecibida ?: 0.0) / programada).toFloat().coerceIn(0f, 1f) },
                                    color = carga.color, trackColor = carga.fondo, modifier = Modifier.fillMaxWidth().height(8.dp)
                                )
                                HorizontalDivider(color = colores.outlineVariant)
                            } else {
                                Text("Cantidad no definida", style = MaterialTheme.typography.titleMedium)
                                if (caso.estado == "PROGRAMADA") Text(
                                    "Esta reposición es anterior al registro de cantidades. El supervisor debe cancelarla y programar una nueva indicando los kilos.",
                                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            "${if (problemas) "Reporte" else "Reposición"} #${caso.id} · Creado ${caso.fecha.format(formato)}",
                            style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant
                        )
                        caso.respuesta?.takeIf { it.isNotBlank() }?.let { texto ->
                            HorizontalDivider(color = colores.outlineVariant)
                            Text(
                                when (caso.estado) {
                                    "RESUELTA" -> "Solución registrada"
                                    "CANCELADA" -> "Motivo de cancelación"
                                    "COMPLETADA" -> "Recepción de alimento"
                                    "PROGRAMADA" -> "Detalle de recepción"
                                    else -> "Respuesta del supervisor"
                                }, style = MaterialTheme.typography.labelLarge
                            )
                            Surface(color = colores.surfaceVariant, shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()) {
                                Text(texto, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium,
                                    color = colores.onSurfaceVariant)
                            }
                            Text("Actualizado ${caso.fechaActualizacion.format(formato)}",
                                style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                        }
                        caso.idMovimiento?.let {
                            Text("Última carga vinculada: movimiento #$it", style = MaterialTheme.typography.bodySmall,
                                color = colores.onSurfaceVariant)
                        }
                        if (rol == RolUsuario.SUPERVISOR && abierto) {
                            if (idCerrar == caso.id) {
                                HorizontalDivider()
                                OutlinedTextField(
                                    value = respuesta,
                                    onValueChange = { respuesta = it; viewModel.corregir(campos.copy(respuesta = null)) },
                                    enabled = !ocupado,
                                    label = { Text(if (problemas) "¿Cómo se solucionó?" else "¿Por qué se cancela?") },
                                    isError = campos.respuesta != null,
                                    trailingIcon = if (campos.respuesta != null) { { Icon(Icons.Default.ErrorOutline, "Error") } } else null,
                                    supportingText = { Text(campos.respuesta ?: "${respuesta.length}/500") },
                                    minLines = 2, modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = { viewModel.cerrar(caso.id, respuesta) },
                                    enabled = !ocupado, modifier = Modifier.fillMaxWidth()
                                ) { Text(if (problemas) "Confirmar solución" else "Confirmar cancelación") }
                                TextButton(onClick = { idCerrar = null; viewModel.limpiarMensaje() }, enabled = !ocupado) { Text("Volver") }
                            } else {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.limpiarMensaje()
                                        idCerrar = caso.id
                                        respuesta = ""
                                        creando = false
                                    }, enabled = !ocupado, modifier = Modifier.fillMaxWidth()
                                ) { Text(if (problemas) "Registrar solución" else "Cancelar esta entrega") }
                            }
                        }
                        if (rol == RolUsuario.OPERARIO && caso.tipo == "REPOSICION" && caso.estado == "PROGRAMADA") {
                            HorizontalDivider()
                            if ((caso.cantidadPendiente() ?: 0.0) > 0) {
                                Text("Registra solo los kilos que llegaron. Si falta una parte, la entrega seguirá en curso.",
                                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                                if (onRegistrarRecepcion != null) Button(
                                    onClick = { onRegistrarRecepcion(caso.id) }, enabled = !ocupado,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Registrar recepción") }
                            }
                        }
                    }
                }
            }
            item {
                Text("Para enviar reportes o guardar cambios necesitas conexión.",
                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
            }
        }
    }
}

private fun etiquetaSeguimientoClara(estado: String): String = when (estado) {
    "PENDIENTE" -> "Pendiente de revisión"
    "PROGRAMADA" -> "Entrega programada"
    "RESUELTA" -> "Problema resuelto"
    "COMPLETADA" -> "Alimento recibido"
    "CANCELADA" -> "Entrega cancelada"
    else -> estado
}


@Composable
private fun DatoSeguimiento(etiqueta: String, valor: String, tinta: Color, fondo: Color, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, color = fondo, contentColor = tinta, shape = MaterialTheme.shapes.medium) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(etiqueta, style = MaterialTheme.typography.labelMedium)
            Text(valor, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun EstadoSeguimiento(estado: String, parcial: Boolean) {
    val colores = MaterialTheme.colorScheme
    val carga = estiloMovimiento(com.example.monitoreosilo.model.TipoMovimiento.CARGA)
    val espera = estiloMovimiento(com.example.monitoreosilo.model.TipoMovimiento.DESCARGA)
    val finalizado = estado == "RESUELTA" || estado == "COMPLETADA"
    val tinta = when {
        finalizado -> carga.color
        estado == "PENDIENTE" || parcial -> espera.color
        estado == "CANCELADA" -> colores.onSurfaceVariant
        else -> colores.primary
    }
    val fondo = when {
        finalizado -> carga.fondo
        estado == "PENDIENTE" || parcial -> espera.fondo
        estado == "CANCELADA" -> colores.surfaceVariant
        else -> colores.primaryContainer
    }
    val icono = when {
        finalizado -> Icons.Default.CheckCircle
        estado == "CANCELADA" -> Icons.Default.Close
        estado == "PENDIENTE" -> Icons.Default.Build
        parcial -> Icons.Default.LocalShipping
        else -> Icons.Default.Schedule
    }
    Surface(color = fondo, contentColor = tinta, shape = MaterialTheme.shapes.small) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icono, null, Modifier.size(18.dp))
            Text(if (parcial) "Recepción parcial" else etiquetaSeguimientoClara(estado),
                style = MaterialTheme.typography.labelLarge)
        }
    }
}

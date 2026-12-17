package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.model.cantidadPendiente
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@Composable
fun RegistrarMovimientoScreen(
    viewModel: MovimientoViewModel,
    idSilo: Long,
    idUsuario: Long,
    onConfirmarMovimiento: () -> Unit,
    idReposicionInicial: Long? = null
) {
    val reposiciones by viewModel.reposiciones.collectAsStateWithLifecycle()
    val actualizando by viewModel.actualizandoReposiciones.collectAsStateWithLifecycle()
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val errores by viewModel.errores.collectAsStateWithLifecycle()
    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val nombreGranja by viewModel.nombreGranja.collectAsStateWithLifecycle()
    var menuReposiciones by remember { mutableStateOf(false) }
    var menuTipos by remember { mutableStateOf(false) }
    val foco = LocalFocusManager.current
    val colores = MaterialTheme.colorScheme
    val numero = remember {
        NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL")).apply { maximumFractionDigits = 3 }
    }
    val datosSilo = silo?.takeIf { it.id == idSilo }
    val codigo = datosSilo?.codigo ?: "Silo #$idSilo"
    val vinculada = formulario.tipo == TipoMovimiento.CARGA && formulario.idReposicion != null
    val reposicion = reposiciones.firstOrNull { it.id == formulario.idReposicion && it.idSilo == idSilo }
    val pendiente = reposicion?.cantidadPendiente()
    val espacio = datosSilo?.let { (it.capacidadTotal - it.nivelActual).coerceAtLeast(0.0) }
    val sugerida = if (pendiente != null && espacio != null) minOf(pendiente, espacio) else null
    LaunchedEffect(viewModel, idSilo, idUsuario, idReposicionInicial) {
        viewModel.iniciarFormulario(idSilo, idUsuario, idReposicionInicial)
    }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(if (vinculada) "Registrar recepción" else "Nuevo movimiento", style = MaterialTheme.typography.headlineSmall)
            Text(listOf(nombreGranja, codigo).filter { it.isNotBlank() }.joinToString(" · "), color = colores.onSurfaceVariant)
            EtiquetaMovimiento(formulario.tipo)
            Text(when (formulario.tipo) {
                TipoMovimiento.CARGA -> "Agrega alimento al silo."
                TipoMovimiento.DESCARGA -> "Registra alimento retirado del silo."
                TipoMovimiento.CONSUMO -> "Registra alimento utilizado para alimentar a los animales."
            }, style = MaterialTheme.typography.bodyMedium, color = colores.onSurfaceVariant)
            if (!vinculada) {
                Text("Tipo de movimiento", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { menuTipos = true }, enabled = !guardando,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        EtiquetaMovimiento(formulario.tipo)
                    }
                    DropdownMenu(menuTipos, onDismissRequest = { menuTipos = false }) {
                        TipoMovimiento.entries.forEach { tipo ->
                            DropdownMenuItem(text = { EtiquetaMovimiento(tipo) }, enabled = !guardando,
                                onClick = { menuTipos = false; viewModel.cambiarTipo(tipo) })
                        }
                    }
                }
            }
            if (formulario.tipo == TipoMovimiento.CARGA) {
                Text(if (vinculada) "Entrega seleccionada" else "Vincular a una reposición (opcional)",
                    style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { menuReposiciones = true }, enabled = !guardando && !actualizando,
                        modifier = Modifier.fillMaxWidth()) {
                        Text(formulario.idReposicion?.let { "Reposición #$it" } ?: "Carga sin reposición vinculada")
                    }
                    DropdownMenu(menuReposiciones, onDismissRequest = { menuReposiciones = false }) {
                        DropdownMenuItem(text = { Text("Sin vincular") },
                            onClick = { viewModel.elegirReposicion(null); menuReposiciones = false })
                        reposiciones.filter { it.idSilo == idSilo }.forEach { caso ->
                            DropdownMenuItem(
                                text = { Text("#${caso.id} · Pendiente: ${numero.format(checkNotNull(caso.cantidadPendiente()))} kg") },
                                onClick = { viewModel.elegirReposicion(caso.id); menuReposiciones = false })
                        }
                    }
                }
                if (actualizando) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                if (vinculada && reposicion != null) {
                    Card(Modifier.fillMaxWidth(), border = BorderStroke(1.dp, colores.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = colores.surface)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(reposicion.descripcion, style = MaterialTheme.typography.titleMedium)
                            Text("Programada: ${reposicion.cantidadProgramada?.let { "${numero.format(it)} kg" } ?: "No definida"}")
                            Text("Recibido: ${reposicion.cantidadRecibida?.let { "${numero.format(it)} kg" } ?: "No registrado"}")
                            Text("Pendiente: ${pendiente?.let { "${numero.format(it)} kg" } ?: "No definido"}",
                                style = MaterialTheme.typography.titleLarge, color = colores.primary)
                        }
                    }
                } else if (vinculada && !actualizando) {
                    Text("Esta entrega no está disponible en los datos guardados. Actualiza la lista o selecciona otra reposición.", color = colores.error)
                }
                TextButton(onClick = viewModel::actualizarReposiciones, enabled = !guardando && !actualizando) {
                    Text("Actualizar reposiciones")
                }
            }
            OutlinedTextField(
                value = formulario.cantidadTexto, onValueChange = viewModel::cambiarCantidad,
                enabled = !guardando, label = { Text(if (vinculada) "Cantidad recibida ahora" else "Cantidad") },
                placeholder = { Text("Ejemplo: 100,5") }, suffix = { Text("kg") },
                isError = errores.cantidad != null,
                supportingText = {
                    Text(errores.cantidad ?: if (vinculada) "Ingresa solo los kilos que llegaron en esta recepción." else "Ingresa una cantidad mayor a cero.")
                },
                trailingIcon = {
                    if (errores.cantidad != null) Icon(Icons.Default.ErrorOutline,
                        contentDescription = "Cantidad inválida", tint = colores.error)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            if (vinculada) {
                espacio?.let { Text("Espacio disponible según el último nivel guardado: ${numero.format(it)} kg",
                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant) }
                if (sugerida != null && sugerida > 0) TextButton(
                    onClick = { viewModel.cambiarCantidad(BigDecimal.valueOf(sugerida).stripTrailingZeros().toPlainString().replace('.', ',')) },
                    enabled = !guardando && !actualizando
                ) { Text("Usar ${numero.format(sugerida)} kg") }
                Text("Si recibes solo una parte, la reposición seguirá en curso por los kilos pendientes.",
                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
            }
            OutlinedTextField(
                value = formulario.observaciones, onValueChange = viewModel::cambiarObservaciones,
                label = { Text("Observaciones (opcional)") }, enabled = !guardando,
                isError = formulario.errorObservaciones != null,
                supportingText = { Text(formulario.errorObservaciones ?: "${formulario.observaciones.length}/500") },
                trailingIcon = if (formulario.errorObservaciones != null) {
                    { Icon(Icons.Default.ErrorOutline, "Observaciones inválidas") }
                } else null,
                minLines = 2, modifier = Modifier.fillMaxWidth()
            )
            errores.general?.let { Text(it, color = colores.error) }
            Button(
                onClick = { foco.clearFocus(); if (viewModel.prepararConfirmacion()) onConfirmarMovimiento() },
                enabled = !guardando && !actualizando && formulario.idSilo == idSilo && formulario.idUsuario == idUsuario,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text(if (vinculada) "Revisar recepción" else "Revisar movimiento") }
            Text("Podrás revisar los datos antes de guardarlos.", style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant)
        }
    }
}

internal fun etiquetaFormularioMovimiento(tipo: TipoMovimiento): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}

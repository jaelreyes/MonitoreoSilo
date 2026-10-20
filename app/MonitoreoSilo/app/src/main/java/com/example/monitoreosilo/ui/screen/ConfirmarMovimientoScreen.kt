package com.example.monitoreosilo.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.cantidadPendiente
import java.text.NumberFormat
import java.util.Locale
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel

@Composable
fun ConfirmarMovimientoScreen(
    viewModel: MovimientoViewModel,
    onVolverEditar: () -> Unit,
    onMovimientoRegistrado: () -> Unit
) {
    val reposiciones by viewModel.reposiciones.collectAsStateWithLifecycle()
    val numero = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL")).apply { maximumFractionDigits = 3 } }
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val errores by viewModel.errores.collectAsStateWithLifecycle()
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val nombreGranja by viewModel.nombreGranja.collectAsStateWithLifecycle()
    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()
    val callback by rememberUpdatedState(onMovimientoRegistrado)
    val context = LocalContext.current
    val programador = remember(context) { ProgramadorAlertas(context.applicationContext) }
    val codigo = silo?.takeIf { it.id == formulario.idSilo }?.codigo ?: "Silo #${formulario.idSilo}"
    BackHandler(enabled = guardando) { /* Espera la respuesta para evitar repetir el registro. */ }
    LaunchedEffect(resultado) {
        if (resultado == true) {
            viewModel.resetearResultado()
            programador.revisarAhora()
            callback()
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(if (formulario.idReposicion != null) "Confirmar recepción" else "Confirmar movimiento", style = MaterialTheme.typography.headlineSmall)
            Text(listOf(nombreGranja, codigo).filter { it.isNotBlank() }.joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Revisa antes de guardar", style = MaterialTheme.typography.titleMedium)
                    DatoConfirmacionMovimiento("Silo", codigo)
                    HorizontalDivider()
                    EtiquetaMovimiento(formulario.tipo)
                    HorizontalDivider()
                    DatoConfirmacionMovimiento(if (formulario.idReposicion != null) "Recibido ahora" else "Cantidad", "${formulario.cantidadTexto.trim()} kg")
                    if (formulario.observaciones.isNotBlank()) {
                        HorizontalDivider()
                        Text("Observaciones", style = MaterialTheme.typography.labelLarge)
                        Text(formulario.observaciones)
                    }
                    formulario.idReposicion?.let {
                        HorizontalDivider()
                        Text("Reposición #$it", style = MaterialTheme.typography.titleMedium)
                        val reposicion = reposiciones.firstOrNull { caso -> caso.id == it && caso.idSilo == formulario.idSilo }
                        reposicion?.cantidadProgramada?.let { cantidad ->
                            DatoConfirmacionMovimiento("Programada", "${numero.format(cantidad)} kg")
                        }
                        val pendiente = reposicion?.cantidadPendiente()
                        val ahora = formulario.cantidadTexto.trim().replace(',', '.').toDoubleOrNull()
                        if (pendiente != null && ahora != null && ahora.isFinite() && ahora > 0 && ahora <= pendiente) {
                            val restante = java.math.BigDecimal.valueOf(pendiente).subtract(java.math.BigDecimal.valueOf(ahora)).toDouble()
                            DatoConfirmacionMovimiento("Pendiente después", "${numero.format(restante)} kg")
                            Text(if (restante == 0.0) "Esta recepción completará la reposición."
                                else "La reposición continuará en curso por el alimento pendiente.")
                        }
                    }
                }
            }
            Text("El nivel del silo se actualizará al guardar.", style = MaterialTheme.typography.bodyMedium)
            errores.cantidad?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            errores.general?.let {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
                    Text(it, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            Button(
                onClick = viewModel::guardarFormulario,
                enabled = !guardando && formulario.idSilo > 0 && formulario.idUsuario > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                if (guardando) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (guardando) "Guardando…" else "Confirmar y guardar")
            }
            OutlinedButton(onClick = onVolverEditar, enabled = !guardando,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Volver a editar") }
        }
    }
}

@Composable
private fun DatoConfirmacionMovimiento(etiqueta: String, valor: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(etiqueta, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
    }
}

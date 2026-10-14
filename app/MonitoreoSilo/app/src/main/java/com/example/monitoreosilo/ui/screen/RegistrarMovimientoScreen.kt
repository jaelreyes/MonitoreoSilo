package com.example.monitoreosilo.ui.screen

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
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel

@Composable
fun RegistrarMovimientoScreen(
    viewModel: MovimientoViewModel,
    idSilo: Long,
    idUsuario: Long,
    onConfirmarMovimiento: () -> Unit
) {
    val formulario by viewModel.formulario.collectAsStateWithLifecycle()
    val errores by viewModel.errores.collectAsStateWithLifecycle()
    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val nombreGranja by viewModel.nombreGranja.collectAsStateWithLifecycle()
    var menuTipos by remember { mutableStateOf(false) }
    val foco = LocalFocusManager.current
    val codigo = silo?.takeIf { it.id == idSilo }?.codigo ?: "Silo #$idSilo"
    LaunchedEffect(viewModel, idSilo, idUsuario) { viewModel.iniciarFormulario(idSilo, idUsuario) }
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("Nuevo movimiento", style = MaterialTheme.typography.headlineSmall)
            Text(listOf(nombreGranja, codigo).filter { it.isNotBlank() }.joinToString(" · "),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Tipo de movimiento", style = MaterialTheme.typography.labelLarge)
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { menuTipos = true }, enabled = !guardando,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(etiquetaFormularioMovimiento(formulario.tipo)) }
                DropdownMenu(expanded = menuTipos, onDismissRequest = { menuTipos = false }) {
                    TipoMovimiento.entries.forEach { tipo ->
                        DropdownMenuItem(
                            text = { Text(etiquetaFormularioMovimiento(tipo)) },
                            enabled = !guardando,
                            onClick = { menuTipos = false; viewModel.cambiarTipo(tipo) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = formulario.cantidadTexto,
                onValueChange = viewModel::cambiarCantidad,
                enabled = !guardando,
                label = { Text("Cantidad") }, placeholder = { Text("Ejemplo: 100,5") },
                suffix = { Text("kg") },
                isError = errores.cantidad != null,
                supportingText = { Text(errores.cantidad ?: "Ingresa una cantidad mayor a cero.") },
                trailingIcon = {
                    if (errores.cantidad != null) Icon(Icons.Default.ErrorOutline,
                        contentDescription = "Cantidad inválida", tint = MaterialTheme.colorScheme.error)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            errores.general?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(
                onClick = {
                    foco.clearFocus()
                    if (viewModel.prepararConfirmacion()) onConfirmarMovimiento()
                },
                enabled = !guardando && formulario.idSilo == idSilo && formulario.idUsuario == idUsuario,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) { Text("Revisar movimiento") }
            Text("En el siguiente paso puedes revisar los datos antes de guardar.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun etiquetaFormularioMovimiento(tipo: TipoMovimiento): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}

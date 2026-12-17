package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.ui.viewmodel.SiloAdminViewModel
import com.example.monitoreosilo.ui.viewmodel.validarSilo

@Composable
fun FormularioSilo(vm: SiloAdminViewModel, idGranja: Long, silo: Silo? = null, cerrar: () -> Unit) {
    val guardando by vm.cargando.collectAsStateWithLifecycle()
    val fallo by vm.errorFormulario.collectAsStateWithLifecycle()
    val exito by vm.mensaje.collectAsStateWithLifecycle()
    var codigo by rememberSaveable(idGranja, silo?.id) { mutableStateOf(silo?.codigo.orEmpty()) }
    var alimento by rememberSaveable(idGranja, silo?.id) { mutableStateOf(silo?.tipoAlimento.orEmpty()) }
    var capacidad by rememberSaveable(idGranja, silo?.id) { mutableStateOf(silo?.capacidadTotal?.toString().orEmpty()) }
    var nivel by rememberSaveable(idGranja, silo?.id) { mutableStateOf("") }
    var enviado by rememberSaveable(idGranja, silo?.id) { mutableStateOf(false) }
    val revision = validarSilo(codigo, alimento, capacidad, nivel, silo?.nivelActual)
    val errores = revision.takeIf { enviado }

    LaunchedEffect(exito, guardando) {
        if (enviado && !guardando && exito != null) cerrar()
    }
    fun cancelar() {
        if (!guardando) {
            vm.limpiarMensajes()
            cerrar()
        }
    }
    AlertDialog(
        onDismissRequest = ::cancelar,
        title = { Text(if (silo == null) "Crear nuevo silo" else "Editar silo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (silo == null) "Granja seleccionada: #$idGranja" else "Silo #${silo.id}",
                    style = MaterialTheme.typography.bodySmall)
                CampoSilo("Código del silo", codigo, errores?.codigo, guardando, ejemplo = "Ej.: SILO-005") { codigo = it }
                CampoSilo("Tipo de alimento", alimento, errores?.alimento, guardando, ejemplo = "Ej.: Maíz") { alimento = it }
                CampoSilo("Capacidad total (kg)", capacidad, errores?.capacidad, guardando, decimal = true) { capacidad = it }
                if (silo == null) {
                    CampoSilo("Nivel actual (kg)", nivel, errores?.nivel, guardando, decimal = true) { nivel = it }
                } else {
                    Text("Nivel actual: ${silo.nivelActual} kg (se modifica mediante movimientos)",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (guardando) LinearProgressIndicator(Modifier.fillMaxWidth())
                fallo?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = !guardando, onClick = {
                enviado = true
                if (revision.valido) {
                    val total = checkNotNull(revision.capacidadKg)
                    if (silo == null) vm.crearSilo(idGranja, codigo, alimento, total, checkNotNull(revision.nivelKg))
                    else vm.actualizarSilo(silo.id, idGranja, codigo, alimento, total)
                }
            }) { Text(if (silo == null) "Guardar" else "Guardar cambios") }
        },
        dismissButton = { TextButton(enabled = !guardando, onClick = ::cancelar) { Text("Cancelar") } }
    )
}

@Composable
private fun CampoSilo(etiqueta: String, texto: String, error: String?, ocupado: Boolean,
                      decimal: Boolean = false, ejemplo: String? = null, cambiar: (String) -> Unit) {
    OutlinedTextField(
        value = texto, onValueChange = cambiar, label = { Text(etiqueta) },
        placeholder = ejemplo?.let { { Text(it) } },
        keyboardOptions = if (decimal) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        singleLine = true, enabled = !ocupado, isError = error != null,
        supportingText = error?.let { { Text(it) } },
        trailingIcon = if (error != null) { { Icon(Icons.Default.ErrorOutline, "Error") } } else null,
        modifier = Modifier.fillMaxWidth()
    )
}

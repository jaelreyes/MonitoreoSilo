package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
    onMovimientoRegistrado: () -> Unit
) {
    var tipoSeleccionado by remember { mutableStateOf(TipoMovimiento.CARGA) }
    var cantidadTexto by remember { mutableStateOf("") }

    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(resultado) {
        if (resultado == true) {
            viewModel.resetearResultado()
            onMovimientoRegistrado()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Registrar movimiento", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(24.dp))

        Text("Tipo de movimiento", style = MaterialTheme.typography.labelLarge)
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoMovimiento.entries.forEach { tipo ->
                FilterChip(
                    selected = tipoSeleccionado == tipo,
                    onClick = { tipoSeleccionado = tipo },
                    label = { Text(etiquetaTipo(tipo)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = cantidadTexto,
            onValueChange = { cantidadTexto = it },
            label = { Text("Cantidad (kg)") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val cantidad = cantidadTexto.toDoubleOrNull() ?: -1.0
                viewModel.registrarMovimiento(idSilo, tipoSeleccionado, cantidad, idUsuario)
            },
            enabled = !guardando && cantidadTexto.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (guardando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Guardar")
            }
        }
    }
}

private fun etiquetaTipo(tipo: TipoMovimiento): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}
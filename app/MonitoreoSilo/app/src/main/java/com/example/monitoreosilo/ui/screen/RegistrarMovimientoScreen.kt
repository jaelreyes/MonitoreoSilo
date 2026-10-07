package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
@Composable
fun RegistrarMovimientoScreen(
    viewModel: MovimientoViewModel,
    idSilo: Long,
    idUsuario: Long,
    onMovimientoRegistrado: () -> Unit
) {
    val context = LocalContext.current

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    var tipoNombre by rememberSaveable {
        mutableStateOf(TipoMovimiento.CARGA.name)
    }

    var cantidadTexto by rememberSaveable {
        mutableStateOf("")
    }

    var mostrarConfirmacion by rememberSaveable {
        mutableStateOf(false)
    }

    val tipoSeleccionado = TipoMovimiento.valueOf(tipoNombre)

    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    LaunchedEffect(resultado) {
        if (resultado == true) {
            viewModel.resetearResultado()
            programadorAlertas.revisarAhora()
            onMovimientoRegistrado()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column {
            Text(
                text = "Nuevo movimiento",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(Modifier.height(6.dp))

            Text(
                text = "Registra el alimento que entra o sale del silo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Agriculture,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Column {
                    Text(
                        text = "Movimiento de alimento",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        text = "Las cantidades se registran en kilogramos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Tipo de movimiento",
                style = MaterialTheme.typography.titleMedium
            )

            TipoMovimiento.entries.forEach { tipo ->
                FilterChip(
                    selected = tipoSeleccionado == tipo,
                    enabled = !guardando,
                    onClick = {
                        tipoNombre = tipo.name
                        viewModel.limpiarError()
                    },
                    label = {
                        Text(etiquetaTipo(tipo))
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = when (tipo) {
                                TipoMovimiento.CARGA ->
                                    Icons.Default.AddCircleOutline

                                TipoMovimiento.DESCARGA ->
                                    Icons.Default.RemoveCircleOutline

                                TipoMovimiento.CONSUMO ->
                                    Icons.Default.Restaurant
                            },
                            contentDescription = null
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OutlinedTextField(
            value = cantidadTexto,
            onValueChange = {
                cantidadTexto = it
                viewModel.limpiarError()
            },
            enabled = !guardando,
            label = { Text("Cantidad") },
            placeholder = { Text("Ejemplo: 100,5") },
            suffix = { Text("kg") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Scale,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (error != null) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Revisa la cantidad",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            },
            isError = error != null,
            supportingText = {
                AnimatedVisibility(visible = error != null) {
                    Text(error.orEmpty())
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal
            ),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize()
        )

        Text(
            text = when (tipoSeleccionado) {
                TipoMovimiento.CARGA ->
                    "La carga aumenta el nivel de alimento."

                TipoMovimiento.DESCARGA ->
                    "La descarga retira alimento del silo."

                TipoMovimiento.CONSUMO ->
                    "El consumo disminuye las existencias."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Button(
            onClick = { mostrarConfirmacion = true },
            enabled = !guardando && cantidadTexto.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .animateContentSize()
        ) {
            if (guardando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )

                Spacer(Modifier.width(10.dp))

                Text("Guardando…")
            } else {
                Icon(
                    imageVector = Icons.Default.Save,
                    contentDescription = null
                )

                Spacer(Modifier.width(10.dp))

                Text("Registrar movimiento")
            }
        }
    }

    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = { mostrarConfirmacion = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null
                )
            },
            title = { Text("Confirmar movimiento") },
            text = {
                Text(
                    "${etiquetaTipo(tipoSeleccionado)} de " +
                            "${cantidadTexto.trim()} kg. " +
                            "El nivel del silo se actualizará al guardar."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarConfirmacion = false

                        viewModel.registrarDesdeFormulario(
                            idSilo = idSilo,
                            tipo = tipoSeleccionado,
                            cantidadTexto = cantidadTexto,
                            idUsuario = idUsuario
                        )
                    }
                ) {
                    Text("Confirmar")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mostrarConfirmacion = false }
                ) {
                    Text("Volver")
                }
            }
        )
    }
}

private fun etiquetaTipo(tipo: TipoMovimiento): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}
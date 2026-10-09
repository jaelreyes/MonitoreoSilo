package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel

@Composable
fun RegistrarMovimientoScreen(
    viewModel: MovimientoViewModel,
    idSilo: Long,
    idUsuario: Long,
    onMovimientoRegistrado: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val colores = MaterialTheme.colorScheme

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    var tipoNombre by rememberSaveable(idSilo, idUsuario) {
        mutableStateOf(TipoMovimiento.CARGA.name)
    }

    var cantidadTexto by rememberSaveable(idSilo, idUsuario) {
        mutableStateOf("")
    }

    var mostrarConfirmacion by rememberSaveable(idSilo, idUsuario) {
        mutableStateOf(false)
    }

    var menuTipos by remember {
        mutableStateOf(false)
    }

    val tipoSeleccionado = TipoMovimiento.valueOf(tipoNombre)

    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val errorCantidad by viewModel.errorCantidad.collectAsStateWithLifecycle()

    val callbackActual by rememberUpdatedState(onMovimientoRegistrado)

    LaunchedEffect(resultado) {
        if (resultado == true) {
            viewModel.resetearResultado()
            programadorAlertas.revisarAhora()
            callbackActual()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 20.dp,
                    vertical = 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Nuevo movimiento",
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    text = "Registra la entrada o salida de alimento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tipo de movimiento",
                    style = MaterialTheme.typography.labelLarge
                )

                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { menuTipos = true },
                        enabled = !guardando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(etiquetaTipo(tipoSeleccionado))
                    }

                    DropdownMenu(
                        expanded = menuTipos,
                        onDismissRequest = { menuTipos = false }
                    ) {
                        TipoMovimiento.entries.forEach { tipo ->
                            DropdownMenuItem(
                                text = {
                                    Text(etiquetaTipo(tipo))
                                },
                                enabled = !guardando,
                                onClick = {
                                    tipoNombre = tipo.name
                                    menuTipos = false
                                    viewModel.limpiarError()
                                }
                            )
                        }
                    }
                }

                Text(
                    text = when (tipoSeleccionado) {
                        TipoMovimiento.CARGA ->
                            "Añade alimento al silo."

                        TipoMovimiento.DESCARGA ->
                            "Retira alimento del silo."

                        TipoMovimiento.CONSUMO ->
                            "Registra el alimento consumido."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colores.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = cantidadTexto,
                onValueChange = {
                    cantidadTexto = it
                    viewModel.limpiarErrorCantidad()
                },
                enabled = !guardando,
                label = { Text("Cantidad") },
                placeholder = { Text("Ejemplo: 100,5") },
                suffix = { Text("kg") },
                isError = errorCantidad != null,
                trailingIcon = {
                    if (errorCantidad != null) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Cantidad inválida",
                            tint = colores.error
                        )
                    }
                },
                supportingText = {
                    Text(
                        text = errorCantidad
                            ?: "Ingresa una cantidad mayor a cero."
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            )

            if (error != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(),
                    color = colores.errorContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = colores.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            text = error.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    viewModel.limpiarError()

                    if (viewModel.validarCantidad(cantidadTexto)) {
                        mostrarConfirmacion = true
                    }
                },
                enabled = !guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .animateContentSize(),
                shape = MaterialTheme.shapes.small
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colores.onPrimary,
                        strokeWidth = 2.dp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text("Guardando…")
                } else {
                    Text("Registrar movimiento")
                }
            }

            Text(
                text = "El nivel del silo se actualizará al guardar.",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }
    }

    if (mostrarConfirmacion) {
        AlertDialog(
            onDismissRequest = {
                if (!guardando) {
                    mostrarConfirmacion = false
                }
            },
            title = {
                Text("Confirmar movimiento")
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = etiquetaTipo(tipoSeleccionado),
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text(
                        text = "${cantidadTexto.trim()} kg",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Text(
                        text = "¿Quieres registrar este movimiento?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !guardando,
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
                    enabled = !guardando,
                    onClick = {
                        mostrarConfirmacion = false
                    }
                ) {
                    Text("Volver")
                }
            }
        )
    }
}

private fun etiquetaTipo(
    tipo: TipoMovimiento
): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}
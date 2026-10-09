package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.ui.viewmodel.SesionViewModel

@Composable
fun LoginScreen(
    viewModel: SesionViewModel,
    onLoginExitoso: () -> Unit
) {
    var rutIngresado by rememberSaveable {
        mutableStateOf("")
    }

    var passwordIngresada by remember {
        mutableStateOf("")
    }

    var mostrarPassword by remember {
        mutableStateOf(false)
    }

    val usuarioActual by viewModel.usuarioActual.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val errorLogin by viewModel.errorLogin.collectAsStateWithLifecycle()
    val errorRut by viewModel.errorRut.collectAsStateWithLifecycle()
    val errorPassword by viewModel.errorPassword.collectAsStateWithLifecycle()

    val callbackActual by rememberUpdatedState(onLoginExitoso)
    val focusManager = LocalFocusManager.current
    val colores = MaterialTheme.colorScheme

    LaunchedEffect(usuarioActual) {
        if (usuarioActual != null) {
            passwordIngresada = ""
            mostrarPassword = false
            callbackActual()
        }
    }

    fun ingresar() {
        if (!cargando) {
            focusManager.clearFocus()

            viewModel.iniciarSesion(
                rutIngresado,
                passwordIngresada
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 24.dp,
                    vertical = 32.dp
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = colores.primaryContainer,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = Icons.Default.Agriculture,
                        contentDescription = null,
                        tint = colores.onPrimaryContainer,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(32.dp)
                    )
                }

                Text(
                    text = "Monitoreo de Silos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colores.primary
                )

                Text(
                    text = "Ingresa para consultar y registrar el alimento.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Iniciar sesión",
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = rutIngresado,
                onValueChange = {
                    rutIngresado = it
                    viewModel.limpiarErrorRut()
                },
                enabled = !cargando,
                label = { Text("RUT") },
                placeholder = { Text("12345678-9") },
                isError = errorRut != null,
                trailingIcon = {
                    if (errorRut != null) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Revisa el RUT",
                            tint = colores.error
                        )
                    }
                },
                supportingText = {
                    if (errorRut != null) {
                        Text(errorRut.orEmpty())
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        focusManager.moveFocus(FocusDirection.Down)
                    }
                ),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = passwordIngresada,
                onValueChange = {
                    passwordIngresada = it
                    viewModel.limpiarErrorPassword()
                },
                enabled = !cargando,
                label = { Text("Contraseña") },
                trailingIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (errorPassword != null) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Revisa la contraseña",
                                tint = colores.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                mostrarPassword = !mostrarPassword
                            },
                            enabled = !cargando
                        ) {
                            Icon(
                                imageVector = if (mostrarPassword) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = if (mostrarPassword) {
                                    "Ocultar contraseña"
                                } else {
                                    "Mostrar contraseña"
                                }
                            )
                        }
                    }
                },
                visualTransformation = if (mostrarPassword) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                isError = errorPassword != null,
                supportingText = {
                    if (errorPassword != null) {
                        Text(errorPassword.orEmpty())
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { ingresar() }
                ),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = errorLogin != null
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = colores.errorContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                            text = errorLogin.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colores.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = { ingresar() },
                enabled = !cargando,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = MaterialTheme.shapes.small
            ) {
                if (cargando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = colores.onPrimary,
                        strokeWidth = 2.dp
                    )

                    Spacer(Modifier.width(10.dp))

                    Text("Ingresando…")
                } else {
                    Text("Ingresar")
                }
            }

            Text(
                text = "Acceso para operarios, supervisores y jefaturas.",
                style = MaterialTheme.typography.bodySmall,
                color = colores.onSurfaceVariant
            )
        }
    }
}
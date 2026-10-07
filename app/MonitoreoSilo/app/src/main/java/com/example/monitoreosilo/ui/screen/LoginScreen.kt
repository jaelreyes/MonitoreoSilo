package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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

    val focusManager = LocalFocusManager.current
    val colores = MaterialTheme.colorScheme

    LaunchedEffect(usuarioActual) {
        if (usuarioActual != null) {
            onLoginExitoso()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colores.primaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Agriculture,
                    contentDescription = null,
                    tint = colores.onPrimaryContainer,
                    modifier = Modifier
                        .padding(20.dp)
                        .size(48.dp)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Monitoreo de Silos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colores.primary
                )

                Text(
                    text = "Información de tu granja, estés donde estés.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = colores.surface
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Bienvenido",
                        style = MaterialTheme.typography.titleLarge
                    )

                    Text(
                        text = "Ingresa tus datos para continuar.",
                        color = colores.onSurfaceVariant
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
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.PersonOutline,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            if (errorRut != null) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "RUT inválido",
                                    tint = colores.error
                                )
                            }
                        },
                        isError = errorRut != null,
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
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (errorPassword != null) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Contraseña requerida",
                                        tint = colores.error
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        mostrarPassword = !mostrarPassword
                                    }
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
                            onDone = {
                                focusManager.clearFocus()
                                viewModel.iniciarSesion(
                                    rutIngresado,
                                    passwordIngresada
                                )
                            }
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    AnimatedVisibility(visible = errorLogin != null) {
                        Surface(
                            color = colores.errorContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorLogin.orEmpty(),
                                color = colores.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.iniciarSesion(
                                rutIngresado,
                                passwordIngresada
                            )
                        },
                        enabled = !cargando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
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
                            Text("Iniciar sesión")
                        }
                    }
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
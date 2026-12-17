package com.example.monitoreosilo.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.example.monitoreosilo.R
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
    onRegistro: () -> Unit = {},
    onRecuperar: (() -> Unit)? = null,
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

    var mostrarAyudaAcceso by rememberSaveable { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.silos_login),
                    contentDescription = "Silos de alimento junto a un galpón avícola",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(145.dp)
                        .clip(MaterialTheme.shapes.medium)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogoSilo()
                    Spacer(Modifier.width(10.dp))
                    Text("Monitoreo de Silos", style = MaterialTheme.typography.headlineSmall, color = colores.primary)
                }

                Text(
                    text = "Control de alimento por granja y silo",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colores.onSurfaceVariant
                )
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = colores.surface),
                border = BorderStroke(1.dp, colores.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
            Text(
                text = "Iniciar sesión",
                style = MaterialTheme.typography.titleLarge
            )

            Text("Ingresa con tu cuenta para continuar.",
                style = MaterialTheme.typography.bodyMedium,
                color = colores.onSurfaceVariant)

            OutlinedTextField(
                value = rutIngresado,
                onValueChange = {
                    rutIngresado = it
                    viewModel.limpiarErrorRut()
                },
                enabled = !cargando,
                label = { Text("RUT") },
                leadingIcon = { Icon(Icons.Default.PersonOutline, contentDescription = null) },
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
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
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

            TextButton(
                onClick = onRecuperar ?: { mostrarAyudaAcceso = true },
                enabled = !cargando,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.Key, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("¿Olvidaste tu contraseña?")
            }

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

                }
            }

            OutlinedButton(onClick = onRegistro, enabled = !cargando, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.PersonAdd, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Registrarse")
            }
        }
    }
    if (mostrarAyudaAcceso) {
        AlertDialog(
            onDismissRequest = { mostrarAyudaAcceso = false },
            title = { Text("Ayuda para iniciar sesión") },
            text = {
                Text(
                    "Para recuperar el acceso, contacta al administrador del sistema " +
                        "o a la persona encargada de tu granja y solicita ayuda con tu cuenta. " +
                        "No compartas tu contraseña."
                )
            },
            confirmButton = {
                TextButton(onClick = { mostrarAyudaAcceso = false }) {
                    Text("Entendido")
                }
            }
        )
    }

}

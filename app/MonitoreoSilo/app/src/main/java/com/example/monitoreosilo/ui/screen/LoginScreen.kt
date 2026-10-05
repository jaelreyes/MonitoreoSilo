package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.ui.viewmodel.SesionViewModel

@Composable
fun LoginScreen(
    viewModel: SesionViewModel,
    onLoginExitoso: () -> Unit
) {
    var rutIngresado by remember { mutableStateOf("") }
    var passwordIngresada by remember { mutableStateOf("") }

    val usuarioActual by viewModel.usuarioActual.collectAsStateWithLifecycle()
    val error by viewModel.errorLogin.collectAsStateWithLifecycle()

    // Apenas el ViewModel confirme el login, avisamos hacia afuera (no navegamos acá directo)
    LaunchedEffect(usuarioActual) {
        if (usuarioActual != null) {
            onLoginExitoso()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Monitoreo de Silos",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Ingresa tu RUT y contraseña para continuar",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = rutIngresado,
            onValueChange = { rutIngresado = it },
            label = { Text("RUT") },
            placeholder = { Text("12345678-9") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = passwordIngresada,
            onValueChange = { passwordIngresada = it },
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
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

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.iniciarSesion(rutIngresado, passwordIngresada) },
            modifier = Modifier.fillMaxWidth(),
            enabled = rutIngresado.isNotBlank() && passwordIngresada.isNotBlank()
        ) {
            Text("Ingresar")
        }
    }
}
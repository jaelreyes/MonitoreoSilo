package com.example.monitoreosilo.ui.screen

import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.R
import com.example.monitoreosilo.ui.viewmodel.*
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import com.example.monitoreosilo.network.*

@Composable
fun LogoSilo() = Image(painterResource(R.drawable.logo_silo), "MonitoreoSilo", Modifier.size(46.dp))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaginaCuenta(titulo: String, volver: (() -> Unit)? = null, contenido: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(c.background).imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally) {
        TopAppBar(
            windowInsets = WindowInsets(0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface, titleContentColor = c.onSurface),
            navigationIcon = {
                if (volver != null) IconButton(onClick = volver) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = c.primary)
                } else Box(Modifier.padding(start = 12.dp)) { LogoSilo() }
            },
            title = {
                Text(if (volver == null) "MonitoreoSilo" else titulo,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                    maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            })
        HorizontalDivider(color = c.outlineVariant)
        key(titulo) {
            Column(Modifier.widthIn(max = 580.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                contenido()
            }
        }
    }
}

@Composable
fun PanelCuenta(contenido: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = c.surface,
        border = BorderStroke(1.dp, c.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = contenido)
    }
}

@Composable
fun GuiaCuenta(icono: ImageVector, titulo: String, texto: String) {
    val c = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = c.primaryContainer, contentColor = c.onPrimaryContainer) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icono, null, tint = c.primary)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(texto, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun AccionCuenta(texto: String, icono: ImageVector, disponible: Boolean, ejecutar: () -> Unit) {
    Button(ejecutar, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = disponible,
        shape = MaterialTheme.shapes.medium) {
        Icon(icono, null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
}

@Composable
fun ConfirmacionCuenta(texto: String, cancelar: () -> Unit, aceptar: () -> Unit) {
    AlertDialog(onDismissRequest = cancelar, containerColor = MaterialTheme.colorScheme.surface,
        icon = { Icon(Icons.Default.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text("Confirmar operación") }, text = { Text(texto) },
        confirmButton = { Button(aceptar) { Text("Confirmar") } },
        dismissButton = { TextButton(cancelar) { Text("Cancelar") } })
}

@Composable
fun Obligatorios() {
    Text("Todos los campos son obligatorios", style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
fun AvisoCuenta(r: RespuestaCuenta) {
    AnimatedVisibility(r.cargando) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
    AnimatedVisibility(r.error != null || r.mensaje != null) {
        val colores = MaterialTheme.colorScheme
        Surface(color = if (r.error != null) colores.errorContainer else colores.primaryContainer,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(if (r.error != null) Icons.Default.ErrorOutline else Icons.Default.CheckCircle, null)
                Text(r.error ?: r.mensaje.orEmpty())
            }
        }
    }
}

@Composable
fun DatosCuenta(vm: CuentaViewModel, datos: MutableMap<Campo, String>, vararg campos: Campo) {
    val r by vm.respuesta.collectAsStateWithLifecycle()
    campos.forEach { campo ->
        key(campo) {
            var visible by remember { mutableStateOf(false) }
            val error = r.errores[campo]
            OutlinedTextField(value = datos.texto(campo), onValueChange = {
                datos[campo] = it
                vm.corregir(campo)
            }, label = { Text(campo.etiqueta) }, enabled = !r.cargando, singleLine = true,
                modifier = Modifier.fillMaxWidth(), isError = error != null,
                supportingText = if (error == null) null else { { Text(error) } },
                shape = MaterialTheme.shapes.medium,
                placeholder = when (campo) {
                    RUT -> { { Text("12345678-5") } }
                    CLAVE, NUEVA -> { { Text("8 o más, letras y números") } }
                    else -> null
                },
                leadingIcon = {
                    if (error != null) Icon(Icons.Default.ErrorOutline, "Error")
                    else Icon(when (campo) {
                        NOMBRE -> Icons.Default.PersonOutline
                        RUT -> Icons.Default.Badge
                        CODIGO -> Icons.Default.Key
                        else -> Icons.Default.Lock
                    }, null, tint = MaterialTheme.colorScheme.primary)
                },
                keyboardOptions = if (campo.privado) KeyboardOptions(keyboardType = KeyboardType.Password,
                    autoCorrectEnabled = false) else KeyboardOptions.Default,
                visualTransformation = if (campo.privado && !visible) PasswordVisualTransformation() else VisualTransformation.None,
                trailingIcon = if (!campo.privado) null else { {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            if (visible) "Ocultar" else "Mostrar")
                    }
                } })
        }
    }
}

@Composable
fun RegistroScreen(vm: RegistroViewModel, volver: () -> Unit) {
    val r by vm.respuesta.collectAsStateWithLifecycle()
    val datos = remember { mutableStateMapOf<Campo, String>() }
    PaginaCuenta("Registrarse", volver) {
        if (r.mensaje == null) {
            GuiaCuenta(Icons.Default.PersonAdd, "Cuenta de operario",
                "Un administrador revisará tu solicitud y te asignará una granja antes de tu primer ingreso.")
            PanelCuenta {
                Obligatorios()
                DatosCuenta(vm, datos, NOMBRE, RUT, CLAVE, REPETIR)
                AccionCuenta("Solicitar cuenta", Icons.Default.PersonAdd, !r.cargando) { vm.registrar(datos.toMap()) }
            }
        } else LaunchedEffect(Unit) { datos.clear() }
        AvisoCuenta(r)
        TextButton(volver, Modifier.fillMaxWidth()) { Text("Volver al inicio de sesión") }
    }
}

@Composable
fun RecuperacionScreen(vm: RecuperacionViewModel, volver: () -> Unit) {
    val r by vm.respuesta.collectAsStateWithLifecycle()
    val paso by vm.paso.collectAsStateWithLifecycle()
    val datos = remember { mutableStateMapOf<Campo, String>() }
    PaginaCuenta("Recuperar contraseña", volver) {
        if (paso != RecuperacionViewModel.Paso.LISTO) {
            val solicitar = paso == RecuperacionViewModel.Paso.SOLICITAR
            GuiaCuenta(Icons.Default.Key, if (solicitar) "1 de 2 · Solicitud" else "2 de 2 · Nueva contraseña",
                "Contacta al administrador de tu granja para obtener el código temporal de recuperación. Este código no se envía automáticamente por correo ni SMS" +
                    if (solicitar) "" else ". Úsalo una sola vez antes del vencimiento indicado por el administrador.")
            PanelCuenta {
                Obligatorios()
                DatosCuenta(vm, datos, RUT)
                if (!solicitar) DatosCuenta(vm, datos, CODIGO, NUEVA, REPETIR)
                AccionCuenta(if (solicitar) "Solicitar recuperación" else "Restablecer contraseña",
                    Icons.Default.LockReset, !r.cargando) { vm.enviar(datos.toMap()) }
            }
            TextButton({
                datos.keys.removeAll { it.privado }
                vm.cambiarPaso(solicitar)
            }, Modifier.fillMaxWidth(), enabled = !r.cargando) { Text(if (solicitar) "Ya tengo un código" else "Solicitar otro código") }
        } else LaunchedEffect(Unit) { datos.clear() }
        AvisoCuenta(r)
        TextButton(volver, Modifier.fillMaxWidth()) { Text("Volver al inicio de sesión") }
    }
}

@Composable
fun PerfilScreen(vm: PerfilViewModel, actualizar: suspend (PerfilDto) -> Unit, salir: () -> Unit, volver: () -> Unit) {
    val p by vm.perfil.collectAsStateWithLifecycle()
    val r by vm.respuesta.collectAsStateWithLifecycle()
    val datos = remember(p?.nombre) { mutableStateMapOf(NOMBRE to p?.nombre.orEmpty()) }
    LaunchedEffect(vm) { vm.cargar(actualizar) }
    PaginaCuenta("Mi perfil", volver) {
        val perfil = p
        if (perfil == null) {
            AvisoCuenta(r)
            if (!r.cargando) OutlinedButton({ vm.cargar(actualizar) }) { Text("Reintentar") }
        } else {
            var confirmar by remember { mutableStateOf(false) }
            PanelCuenta {
                IdentidadCuenta(perfil, perfil.idGranja?.let { "Granja asignada #$it" })
                HorizontalDivider()
                Text("Nombre obligatorio", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DatosCuenta(vm, datos, NOMBRE)
                OutlinedButton({ vm.guardar(datos.toMap(), actualizar) }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = MaterialTheme.shapes.medium, enabled = !r.cargando) {
                    Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Guardar nombre")
                }
            }
            AvisoCuenta(r)
            PanelCuenta {
                GuiaCuenta(Icons.Default.Lock, "Cambio de contraseña", "Al confirmar se cerrarán todas tus sesiones.")
                Obligatorios()
                DatosCuenta(vm, datos, ACTUAL, NUEVA, REPETIR)
                AccionCuenta("Cambiar contraseña", Icons.Default.LockReset, !r.cargando) { confirmar = true }
            }
            if (confirmar) ConfirmacionCuenta("¿Cambiar tu contraseña y cerrar todas tus sesiones?",
                { confirmar = false }) {
                confirmar = false
                vm.cambiar(datos.toMap(), salir)
            }
        }
    }
}

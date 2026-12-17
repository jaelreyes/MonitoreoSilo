package com.example.monitoreosilo.ui.screen

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.PersistableBundle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.ui.viewmodel.*
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import com.example.monitoreosilo.network.*

import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.example.monitoreosilo.model.*
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun InicioAdmin(usuario: Usuario, usuarios: () -> Unit, solicitudes: () -> Unit,
                perfil: () -> Unit, salir: () -> Unit, pendientes: () -> Unit) {
    val c = MaterialTheme.colorScheme
    PaginaCuenta("Administración") {
        Row(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF12365E), Color(0xFF245CA6))),
            MaterialTheme.shapes.large).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Administración", color = Color(0xFFD9EBFF), style = MaterialTheme.typography.labelLarge)
                Text("Hola, ${usuario.nombre}", color = Color.White, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Default.VerifiedUser, null, Modifier.size(16.dp), tint = Color.White)
                    Text(usuario.rol.name, color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            Icon(Icons.Default.Factory, null, Modifier.size(58.dp), tint = Color(0xFFB7D8FF))
        }
        Text("Gestión del sistema", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        AccesoAdmin(Icons.Default.Group, "Usuarios", "Crear, editar y gestionar accesos", usuarios)
        AccesoAdmin(Icons.Default.PersonAdd, "Solicitudes pendientes", "Revisar altas y asignar granjas", pendientes)
        AccesoAdmin(Icons.Default.Key, "Recuperaciones", "Verificar identidad y emitir códigos", solicitudes)
        AccesoAdmin(Icons.Default.PersonOutline, "Mi perfil", "Actualizar nombre y contraseña", perfil)
        OutlinedButton(salir, Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = MaterialTheme.shapes.medium,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = c.error)) {
            Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión")
        }
    }
}

@Composable
private fun AccesoAdmin(icono: ImageVector, titulo: String, detalle: String, abrir: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(onClick = abrir, modifier = Modifier.fillMaxWidth(), color = c.surface,
        shape = MaterialTheme.shapes.large, border = BorderStroke(1.dp, c.outlineVariant)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icono, null, Modifier.background(c.primaryContainer, MaterialTheme.shapes.medium).padding(10.dp),
                tint = c.primary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null, tint = c.primary)
        }
    }
}

@Composable
fun IdentidadCuenta(u: PerfilDto, granja: String?) {
    val c = MaterialTheme.colorScheme
    val (icono, fondo, tinta) = when (u.estado) {
        EstadoCuenta.ACTIVA -> Triple(Icons.Default.CheckCircle, Color(0xFFE1F5ED), Color(0xFF126344))
        EstadoCuenta.PENDIENTE -> Triple(Icons.Default.Schedule, Color(0xFFFFF1CB), Color(0xFF805000))
        EstadoCuenta.DESACTIVADA -> Triple(Icons.Default.Block, c.errorContainer, c.onErrorContainer)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Default.PersonOutline, null,
            Modifier.background(c.primaryContainer, MaterialTheme.shapes.large).padding(10.dp), tint = c.primary)
        Column {
            Text(u.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("RUT  ${u.rut}", style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(u.rol.name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = c.primary)
        Row(Modifier.background(fondo, MaterialTheme.shapes.small).padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icono, null, Modifier.size(16.dp), tint = tinta)
            Text(u.estado.name, style = MaterialTheme.typography.labelMedium, color = tinta)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Agriculture, null, Modifier.size(20.dp), tint = c.onSurfaceVariant)
        Text(granja ?: "Sin granja asignada", style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun <T> SelectorCuenta(titulo: String, valor: String, opciones: List<T>, etiqueta: (T) -> String,
                               error: String? = null, habilitado: Boolean = true,
                               seleccionar: (T) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton({ abierto = true }, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = habilitado,
            border = BorderStroke(1.dp, if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline),
            shape = MaterialTheme.shapes.medium) {
            Icon(when (titulo) { "Rol" -> Icons.Default.Badge; "Granja" -> Icons.Default.Agriculture; else -> Icons.Default.FilterList }, null)
            Spacer(Modifier.width(10.dp))
            Text("$titulo · $valor", Modifier.weight(1f))
            if (error != null) Icon(Icons.Default.ErrorOutline, "Error", tint = MaterialTheme.colorScheme.error)
            Icon(Icons.Default.ArrowDropDown, null)
        }
        DropdownMenu(abierto, { abierto = false }, containerColor = MaterialTheme.colorScheme.surface) {
            opciones.forEach { opcion ->
                DropdownMenuItem(text = { Text(etiqueta(opcion)) }, onClick = {
                    seleccionar(opcion)
                    abierto = false
                })
            }
        }
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

private class ConfirmarAccion(val texto: String, val ejecutar: () -> Unit)

@Composable
fun UsuarioAdminScreen(vm: UsuarioAdminViewModel, idPropio: Long, recuperacion: Boolean, pendientes: Boolean = false, volver: () -> Unit) {
    val lista by vm.lista.collectAsStateWithLifecycle()
    val r by vm.respuesta.collectAsStateWithLifecycle()
    var busqueda by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf<EstadoCuenta?>(if (pendientes) EstadoCuenta.PENDIENTE else null) }
    var formulario by remember { mutableStateOf(false) }
    var seleccionado by remember { mutableStateOf<PerfilDto?>(null) }
    var confirmar by remember { mutableStateOf<ConfirmarAccion?>(null) }
    var generado by remember { mutableStateOf<CodigoTemporal?>(null) }
    LaunchedEffect(vm) { vm.cargar() }
    fun cerrar() {
        if (!r.cargando) {
            formulario = false
            vm.limpiar()
        }
    }
    BackHandler(formulario) { cerrar() }
    if (formulario) {
        val u = seleccionado
        val datos = remember { mutableStateMapOf(NOMBRE to u?.nombre.orEmpty()) }
        var rol by remember { mutableStateOf(u?.rol ?: RolUsuario.OPERARIO) }
        var granja by remember { mutableStateOf(u?.idGranja) }
        var intento by remember { mutableStateOf(false) }
        val aprobar = u?.estado == EstadoCuenta.PENDIENTE
        PaginaCuenta(if (u == null) "Nuevo usuario" else if (aprobar) "Aprobar cuenta" else "Editar usuario", ::cerrar) {
            GuiaCuenta(Icons.Default.Badge, u?.let { "RUT  ${it.rut}" } ?: "Datos de acceso",
                if (aprobar) "Verifica la identidad y asigna el rol y la granja antes de activar la cuenta."
                else "El rol define los permisos de acceso. Selecciona la granja correspondiente.")
            PanelCuenta {
                Obligatorios()
                DatosCuenta(vm, datos, NOMBRE)
                if (u == null) DatosCuenta(vm, datos, RUT, CLAVE, REPETIR)
                Text("Permisos y ubicación", style = MaterialTheme.typography.titleMedium)
                SelectorCuenta("Rol", rol.name, RolUsuario.entries, { it.name }, habilitado = !r.cargando) { rol = it }
                val nombreGranja = lista.granjas.find { it.id == granja }?.nombre ?: "Seleccionar"
                SelectorCuenta("Granja", nombreGranja, lista.granjas, { it.nombre },
                    error = if (intento) vm.errorGranja(granja) else null, habilitado = !r.cargando) { granja = it.id }
                AvisoCuenta(r)
                AccionCuenta(if (aprobar) "Aprobar y activar" else "Guardar usuario", Icons.Default.Check, !r.cargando) {
                    intento = true
                    if (!vm.validarFormulario(u, datos, granja)) return@AccionCuenta
                    confirmar = ConfirmarAccion("Confirma la identidad del titular y la asignación del rol $rol en $nombreGranja." +
                        if (aprobar) " La cuenta quedará activa." else "") {
                        vm.guardar(idPropio, u, datos.toMap(), rol, granja, aprobar) {
                            datos.clear()
                            formulario = false
                        }
                    }
                }
            }
        }
    } else {
        PaginaCuenta(if (recuperacion) "Recuperaciones" else if (pendientes && filtro == EstadoCuenta.PENDIENTE)
            "Solicitudes pendientes" else "Usuarios", volver) {
            PanelCuenta {
                val total = lista.usuarios.size
                val porAprobar = lista.usuarios.count { it.estado == EstadoCuenta.PENDIENTE }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (recuperacion) "Solicitudes de recuperación" else
                        "$total ${if (total == 1) "cuenta" else "cuentas"} · $porAprobar ${if (porAprobar == 1) "pendiente" else "pendientes"}",
                        Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    IconButton({ vm.cargar() }, enabled = !r.cargando) { Icon(Icons.Default.Refresh, "Actualizar") }
                }
                OutlinedTextField(busqueda, { busqueda = it }, Modifier.fillMaxWidth(), singleLine = true,
                    shape = MaterialTheme.shapes.medium, label = { Text("Buscar por nombre o RUT") }, leadingIcon = { Icon(Icons.Default.Search, null) })
                if (!recuperacion) {
                    SelectorCuenta("Estado", filtro?.name ?: "Todos", listOf(null) + EstadoCuenta.entries,
                        { it?.name ?: "Todos" }) { filtro = it }
                    AccionCuenta("Nuevo usuario", Icons.Default.PersonAdd, !r.cargando) {
                        vm.limpiar()
                        seleccionado = null
                        formulario = true
                    }
                } else {
                    Text("Verifica la identidad antes de entregar un código temporal.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            AvisoCuenta(r)
            val visibles = lista.filtrar(busqueda, filtro, recuperacion)
            if (visibles.isEmpty() && !r.cargando && r.error == null) {
                GuiaCuenta(Icons.Default.Search, "No hay resultados para mostrar.",
                    if (busqueda.isNotBlank()) "Prueba con otro nombre o RUT." else "Puedes actualizar la lista con el botón superior.")
            }
            visibles.forEach { u ->
                key(u.id) {
                    PanelCuenta {
                            IdentidadCuenta(u, lista.granjas.find { it.id == u.idGranja }?.nombre)
                            HorizontalDivider()
                            if (u.id == idPropio) Text("Tu cuenta · Usa Mi perfil")
                            else if (recuperacion) {
                                Button({
                                    confirmar = ConfirmarAccion("¿Verificaste por un canal interno la identidad de ${u.nombre}, RUT ${u.rut}? Si hay un código vigente, se reemplazará sin ampliar su plazo ni sus intentos. Entrega el código solo en privado.") {
                                        vm.emitir(idPropio, u.id) { generado = it }
                                    }
                                }, enabled = !r.cargando) { Text("Generar código") }
                            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton({
                                    vm.limpiar()
                                    seleccionado = u
                                    formulario = true
                                }, enabled = !r.cargando) {
                                    Text(if (u.estado == EstadoCuenta.PENDIENTE) "Revisar y aprobar" else "Editar")
                                }
                                if (u.estado != EstadoCuenta.PENDIENTE) {
                                    val accion = if (u.estado == EstadoCuenta.ACTIVA) "Desactivar" else "Activar"
                                    TextButton({
                                        confirmar = ConfirmarAccion("¿$accion la cuenta de ${u.nombre}? Se invalidarán sus sesiones.") {
                                            vm.cambiarEstado(idPropio, u)
                                        }
                                    }, enabled = !r.cargando, colors = ButtonDefaults.textButtonColors(
                                        contentColor = if (u.estado == EstadoCuenta.ACTIVA) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary)) { Text(accion) }
                                }
                            }
                        }
                    }
            }
        }
    }

    confirmar?.let { accion ->
        ConfirmacionCuenta(accion.texto, { confirmar = null }) {
            confirmar = null
            accion.ejecutar()
        }
    }
    generado?.let { codigo ->
        val contexto = LocalContext.current
        var copiado by remember(codigo) { mutableStateOf<Boolean?>(null) }
        val caducidad = Instant.parse(codigo.vence)
        val vence = caducidad.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        LaunchedEffect(codigo) {
            kotlinx.coroutines.delay((caducidad.toEpochMilli() - System.currentTimeMillis()).coerceAtLeast(0))
            generado = null
        }
        AlertDialog(onDismissRequest = { generado = null },
            containerColor = MaterialTheme.colorScheme.surface,
            icon = { Icon(Icons.Default.Key, null) },
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            title = { Text("Código de un solo uso") }, text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(codigo.codigo, style = MaterialTheme.typography.titleMedium,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                    Text("Vence a las $vence. Solo se mostrará aquí. Entrégalo en privado y cierra esta ventana.")
                    if (copiado == false) {
                        Text("No se pudo copiar el código.", color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    }
                }
            }, dismissButton = {
                TextButton(onClick = {
                    if (!Instant.now().isBefore(caducidad)) {
                        generado = null
                        return@TextButton
                    }
                    val clip = ClipData.newPlainText("Código de un solo uso", codigo.codigo)
                    clip.description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                    copiado = try {
                        contexto.getSystemService(ClipboardManager::class.java)?.let {
                            it.setPrimaryClip(clip)
                            true
                        } ?: false
                    } catch (_: SecurityException) {
                        false
                    }
                }, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                    Icon(if (copiado == true) Icons.Default.Check else Icons.Default.ContentCopy,
                        null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (copiado == true) "Código copiado" else "Copiar código")
                }
            }, confirmButton = { TextButton({ generado = null }) { Text("Cerrar") } })
    }
}

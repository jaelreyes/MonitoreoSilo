package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.ui.viewmodel.SeleccionMovimientoViewModel
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SeleccionMovimientoScreen(
    viewModel: SeleccionMovimientoViewModel,
    usuario: Usuario,
    idGranjaInicial: Long,
    onContinuar: (Long, Long) -> Unit
) {
    val granjas by viewModel.granjas.collectAsStateWithLifecycle()
    val silos by viewModel.silos.collectAsStateWithLifecycle()
    val idGranja by viewModel.idGranja.collectAsStateWithLifecycle()
    val idSilo by viewModel.idSilo.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var menuGranja by remember(idGranja) { mutableStateOf(false) }
    var menuSilo by remember(idGranja) { mutableStateOf(false) }
    val disponibles = silos.filter { it.idGranja == idGranja }
    val elegido = disponibles.firstOrNull { it.id == idSilo }
    val nombreGranja = granjas.firstOrNull { it.id == idGranja }?.nombre ?: "Granja #$idGranja"
    val numero = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CL")).apply { maximumFractionDigits = 1 } }
    val fecha = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm") }
    val colores = MaterialTheme.colorScheme
    val escala = LocalDensity.current.fontScale
    LaunchedEffect(viewModel, usuario.id) { viewModel.iniciar(usuario, idGranjaInicial) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val amplia = maxWidth >= 600.dp && escala <= 1.3f
        val selectores: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Granja", style = MaterialTheme.typography.labelLarge)
                if (usuario.rol == RolUsuario.JEFATURA) {
                    Box(Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { menuGranja = true }, enabled = granjas.isNotEmpty() && !cargando,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(nombreGranja, modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(menuGranja, onDismissRequest = { menuGranja = false }) {
                            granjas.sortedBy { it.nombre }.forEach { granja ->
                                DropdownMenuItem(text = { Text(granja.nombre) }, onClick = {
                                    menuGranja = false; menuSilo = false; viewModel.seleccionarGranja(granja.id)
                                })
                            }
                        }
                    }
                } else Text(nombreGranja, style = MaterialTheme.typography.titleMedium)
                Text("Silo", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { menuSilo = true }, enabled = disponibles.isNotEmpty() && !cargando,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(elegido?.codigo ?: "Seleccionar silo", modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(menuSilo, onDismissRequest = { menuSilo = false }) {
                        disponibles.sortedBy { it.codigo }.forEach { silo ->
                            DropdownMenuItem(text = { Text(silo.codigo) }, onClick = {
                                menuSilo = false; viewModel.seleccionarSilo(silo.id)
                            })
                        }
                    }
                }
                if (!cargando && disponibles.isEmpty()) Text("No hay silos guardados para esta granja. Actualiza para comprobar los datos.",
                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
            }
        }
        val detalle: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (elegido != null) {
                    val color = when (elegido.estadoSilo) {
                        EstadoSilo.NORMAL -> colores.primary
                        EstadoSilo.ADVERTENCIA -> colores.tertiary
                        EstadoSilo.CRITICO -> colores.error
                    }
                    val estado = when (elegido.estadoSilo) {
                        EstadoSilo.NORMAL -> "Normal"
                        EstadoSilo.ADVERTENCIA -> "Advertencia"
                        EstadoSilo.CRITICO -> "Crítico"
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = colores.surface),
                        border = BorderStroke(1.dp, colores.outlineVariant), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(elegido.codigo, style = MaterialTheme.typography.titleLarge)
                            Text("$nombreGranja · $estado", color = color)
                            Text("Disponible: ${numero.format(elegido.nivelActual)} kg", style = MaterialTheme.typography.titleMedium)
                            Text("Capacidad: ${numero.format(elegido.capacidadTotal)} kg")
                            val proporcion = if (elegido.capacidadTotal > 0)
                                (elegido.nivelActual / elegido.capacidadTotal).toFloat().coerceIn(0f, 1f) else 0f
                            LinearProgressIndicator(progress = { proporcion }, color = color, modifier = Modifier.fillMaxWidth())
                            Text("${numero.format(proporcion * 100)}% disponible", color = color)
                            Text("Actualizado: ${elegido.fechaActualizacion.format(fecha)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Button(onClick = { elegido?.let { onContinuar(it.idGranja, it.id) } },
                    enabled = elegido != null && !cargando, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Continuar") }
                Text("En el siguiente paso ingresarás el tipo y la cantidad.",
                    style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
            }
        }
        Column(Modifier.widthIn(max = 1000.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Nuevo movimiento", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                IconButton(onClick = viewModel::actualizar, enabled = !cargando) { Icon(Icons.Default.Refresh, "Actualizar selección") }
            }
            Text("Selecciona la granja y el silo donde registrarás el movimiento.", color = colores.onSurfaceVariant)
            if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error != null) AvisoSincronizacion(mensaje = error, cargando = cargando,
                onReintentar = viewModel::actualizar, onCerrar = viewModel::limpiarError)
            if (amplia) Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f)) { selectores() }
                Column(Modifier.weight(1f)) { detalle() }
            } else { selectores(); detalle() }
        }
    }
}

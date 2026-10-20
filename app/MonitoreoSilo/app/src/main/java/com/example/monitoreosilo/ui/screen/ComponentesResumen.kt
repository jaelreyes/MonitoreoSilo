package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.monitoreosilo.R
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.EstimacionConsumo
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.ui.viewmodel.ResumenUiState
import java.text.NumberFormat
import java.time.format.DateTimeFormatter

@Composable
internal fun AvisoResumenVisual(texto: String) {
    val colores = MaterialTheme.colorScheme
    Surface(color = colores.primaryContainer, contentColor = colores.onPrimaryContainer,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(texto, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun TarjetaEstimacion(silo: Silo, estimacion: EstimacionConsumo?, numero: NumberFormat) {
    val colores = MaterialTheme.colorScheme
    val promedio = estimacion?.promedioDiario?.takeIf { it.isFinite() && it > 0 }
    val dias = estimacion?.diasRestantes?.takeIf { it.isFinite() && it >= 0 }
    val pendiente = promedio == null || dias == null
    val consumo = estiloMovimiento(TipoMovimiento.CONSUMO)
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colores.surface),
        border = BorderStroke(1.dp, colores.outlineVariant.copy(alpha = 0.6f))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = colores.primaryContainer, shape = MaterialTheme.shapes.medium) {
                    Icon(painterResource(R.drawable.ic_silo), contentDescription = null, tint = colores.primary,
                        modifier = Modifier.padding(10.dp).size(26.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(silo.codigo, style = MaterialTheme.typography.titleMedium)
                    Text(silo.tipoAlimento?.takeIf { it.isNotBlank() } ?: "Tipo de alimento no informado",
                        style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                }
            }
            if (pendiente) Surface(color = colores.surfaceVariant, contentColor = colores.onSurfaceVariant,
                shape = MaterialTheme.shapes.small) {
                Text("Estimación pendiente", Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium)
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth < 290.dp || LocalDensity.current.fontScale > 1.3f) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        CifraEstimacion("Consumo diario", promedio?.let { numero.format(it) }, "kg/día", consumo.color)
                        HorizontalDivider(color = colores.outlineVariant)
                        CifraEstimacion("Duración estimada", dias?.let { numero.format(it) }, "días", colores.primary)
                    }
                } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CifraEstimacion("Consumo diario", promedio?.let { numero.format(it) }, "kg/día", consumo.color, Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(68.dp), color = colores.outlineVariant)
                    CifraEstimacion("Duración estimada", dias?.let { numero.format(it) }, "días", colores.primary, Modifier.weight(1f))
                }
            }
            HorizontalDivider(color = colores.outlineVariant)
            Text(when {
                promedio == null -> "Aún faltan registros de consumo."
                dias == null -> "No se pudo calcular la duración con el nivel disponible."
                else -> "Calculado con los últimos 7 días completos."
            }, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
        }
    }
}

@Composable
private fun CifraEstimacion(etiqueta: String, cifra: String?, unidad: String, tinta: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(cifra ?: "—", style = MaterialTheme.typography.headlineMedium,
            color = if (cifra == null) MaterialTheme.colorScheme.onSurfaceVariant else tinta)
        if (cifra != null) Text(unidad, style = MaterialTheme.typography.labelLarge, color = tinta)
    }
}

@Composable
internal fun VistaPreviaReporte(nombreGranja: String, resumen: ResumenUiState, numero: NumberFormat) {
    val colores = MaterialTheme.colorScheme
    val silos = resumen.silosDisponibles.filter { resumen.idSiloSeleccionado == null || it.id == resumen.idSiloSeleccionado }
    val seleccion = if (resumen.idSiloSeleccionado == null) "Todos los silos"
        else silos.firstOrNull()?.codigo ?: "Silo seleccionado"
    val fecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colores.surface),
        border = BorderStroke(1.dp, colores.outlineVariant.copy(alpha = 0.6f))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = colores.error, modifier = Modifier.size(36.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Reporte de alimento", style = MaterialTheme.typography.titleMedium)
                    Text(nombreGranja, style = MaterialTheme.typography.bodyMedium)
                    Text(seleccion, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                }
            }
            // Vista previa de datos reales de la misma selección usada para exportar.
            Surface(color = colores.surfaceVariant.copy(alpha = 0.5f), shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Vista previa del contenido", style = MaterialTheme.typography.labelLarge, color = colores.primary)
                    Text("${silos.size} silo(s) incluidos", style = MaterialTheme.typography.bodySmall)
                    Text("${numero.format(silos.sumOf { it.nivelActual })} kg disponibles",
                        style = MaterialTheme.typography.titleLarge, color = colores.primary)
                    silos.take(3).forEach { silo ->
                        HorizontalDivider(color = colores.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(silo.codigo, style = MaterialTheme.typography.labelLarge)
                            Text("${numero.format(silo.nivelActual)} kg · ${silo.tipoAlimento ?: "Alimento no informado"}",
                                style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
                        }
                    }
                    if (silos.size > 3) Text("Y ${silos.size - 3} silo(s) más en el PDF", style = MaterialTheme.typography.bodySmall)
                    if (silos.isEmpty()) Text("Selecciona una granja con silos para generar el reporte.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("El reporte incluye", style = MaterialTheme.typography.titleSmall)
            ContenidoReporte(Icons.Default.Inventory2, "Alimento disponible y estado", colores.primary)
            ContenidoReporte(Icons.Default.Restaurant, "Consumo y duración estimada", estiloMovimiento(TipoMovimiento.CONSUMO).color)
            ContenidoReporte(Icons.Default.SwapVert, "Cargas, descargas y consumo", colores.primary)
            Text("Movimientos de los últimos 7 días\n${resumen.fechaCorte.minusDays(7).format(fecha)} a ${resumen.fechaCorte.format(fecha)}",
                style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant)
        }
    }
    AvisoResumenVisual("Las estimaciones pendientes se indicarán en el PDF. Actualiza los datos antes de exportar.")
}

@Composable
private fun ContenidoReporte(icono: ImageVector, texto: String, tinta: Color) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(color = tinta.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small) {
            Icon(icono, contentDescription = null, tint = tinta, modifier = Modifier.padding(8.dp).size(20.dp))
        }
        Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

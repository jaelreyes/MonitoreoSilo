package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.South
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.monitoreosilo.model.TipoMovimiento

// La misma identidad visual en formularios, historiales y resumen.
data class EstiloMovimiento(val texto: String, val color: Color, val fondo: Color, val icono: ImageVector)

@Composable
fun estiloMovimiento(tipo: TipoMovimiento): EstiloMovimiento {
    val oscuro = isSystemInDarkTheme()
    return when (tipo) {
        TipoMovimiento.CARGA -> EstiloMovimiento("Carga", if (oscuro) Color(0xFF91D5AD) else Color(0xFF176B47),
            if (oscuro) Color(0xFF123D2B) else Color(0xFFE4F4EB), Icons.Default.South)
        TipoMovimiento.DESCARGA -> EstiloMovimiento("Descarga", if (oscuro) Color(0xFFFFCE88) else Color(0xFF885000),
            if (oscuro) Color(0xFF493215) else Color(0xFFFFF0D9), Icons.Default.North)
        TipoMovimiento.CONSUMO -> EstiloMovimiento("Consumo", if (oscuro) Color(0xFFD8BEFF) else Color(0xFF6940A0),
            if (oscuro) Color(0xFF38264F) else Color(0xFFF1E9FC), Icons.Default.Restaurant)
    }
}

@Composable
fun EtiquetaMovimiento(tipo: TipoMovimiento, modifier: Modifier = Modifier) {
    val estilo = estiloMovimiento(tipo)
    Surface(modifier = modifier, color = estilo.fondo, contentColor = estilo.color,
        shape = MaterialTheme.shapes.small) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(estilo.icono, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(estilo.texto, style = MaterialTheme.typography.labelLarge)
        }
    }
}

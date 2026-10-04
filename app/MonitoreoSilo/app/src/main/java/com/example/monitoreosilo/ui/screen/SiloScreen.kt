package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
import androidx.compose.foundation.clickable

@Composable
fun SilosScreen(
    viewModel: SiloListViewModel,
    idGranja: Long,
    onSiloClick: (Long) -> Unit
) {
    val silos by viewModel.silos.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()

    LaunchedEffect(idGranja) {
        viewModel.cargarSilos(idGranja)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (cargando && silos.isEmpty()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        } else if (silos.isEmpty()) {
            Text(
                text = "No hay silos registrados para esta granja",
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(silos) { silo ->
                    SiloCard(silo = silo, onClick = { onSiloClick(silo.id) })
                }
            }
        }
    }
}

@Composable
private fun SiloCard(silo: Silo, onClick: () -> Unit) {
    val colorEstado = when (silo.estadoSilo) {
        EstadoSilo.NORMAL -> Color(0xFF4CAF50)
        EstadoSilo.ADVERTENCIA -> Color(0xFFFFC107)
        EstadoSilo.CRITICO -> Color(0xFFF44336)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick) // nota: requiere el import de abajo
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(colorEstado)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(silo.codigo, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${silo.nivelActual.toInt()} / ${silo.capacidadTotal.toInt()} kg",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Text(
                "${silo.porcentajeDisponible}%",
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}
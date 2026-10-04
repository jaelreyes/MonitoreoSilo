package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.ui.viewmodel.SiloDetailViewModel

@Composable
fun SiloDetailScreen(
    viewModel: SiloDetailViewModel,
    idSilo: Long,
    onRegistrarMovimiento: () -> Unit
) {
    val silo by viewModel.silo.collectAsStateWithLifecycle()
    val historial by viewModel.historial.collectAsStateWithLifecycle()

    LaunchedEffect(idSilo) {
        viewModel.cargarDetalle(idSilo)
    }

    if (silo == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
        return
    }

    val datosSilo = silo!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(datosSilo.codigo, style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Nivel actual: ${datosSilo.nivelActual.toInt()} kg")
                Text("Capacidad total: ${datosSilo.capacidadTotal.toInt()} kg")
                Text("Disponible: ${datosSilo.porcentajeDisponible}%")
                Text("Estado: ${datosSilo.estadoSilo}")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onRegistrarMovimiento,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrar movimiento")
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text("Historial de movimientos", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        if (historial.isEmpty()) {
            Text("Sin movimientos registrados todavía")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(historial) { mov ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(etiquetaTipo(mov.tipoMovimiento))
                            Text("${mov.cantidad.toInt()} kg")
                        }
                    }
                }
            }
        }
    }
}

private fun etiquetaTipo(tipo: TipoMovimiento): String = when (tipo) {
    TipoMovimiento.CARGA -> "Carga"
    TipoMovimiento.DESCARGA -> "Descarga"
    TipoMovimiento.CONSUMO -> "Consumo"
}
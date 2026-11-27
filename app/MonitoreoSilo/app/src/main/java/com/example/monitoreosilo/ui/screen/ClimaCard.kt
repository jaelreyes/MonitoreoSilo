package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.monitoreosilo.ui.viewmodel.ClimaViewModel

@Composable
fun ClimaCard(
    climaViewModel: ClimaViewModel = viewModel()
) {
    val clima by climaViewModel.clima.collectAsState()
    val cargando by climaViewModel.cargando.collectAsState()
    val error by climaViewModel.error.collectAsState()

    // Coordenadas fijas de demostración: Melipilla.
    val latitud = -33.69
    val longitud = -71.21

    LaunchedEffect(climaViewModel) {
        climaViewModel.obtenerClima(latitud, longitud)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "Condiciones meteorológicas",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    enabled = !cargando,
                    onClick = {
                        climaViewModel.obtenerClima(
                            latitud,
                            longitud
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Actualizar clima"
                    )
                }
            }

            Text(
                text = "Melipilla · Ubicación de demostración",
                style = MaterialTheme.typography.bodySmall
            )

            val climaActual = clima?.current

            when {
                cargando -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp)
                    )

                    Text("Consultando información meteorológica...")
                }

                error != null -> {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error
                    )

                    TextButton(
                        onClick = {
                            climaViewModel.obtenerClima(
                                latitud,
                                longitud
                            )
                        }
                    ) {
                        Text("Reintentar")
                    }
                }

                climaActual != null -> {
                    Text(
                        text = "${climaActual.temperature_2m} °C",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text(
                        text = descripcionClima(
                            climaActual.weather_code
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    HorizontalDivider()

                    Text(
                        text = "Humedad: ${climaActual.relative_humidity_2m} %"
                    )

                    Text(
                        text = "Viento: ${climaActual.wind_speed_10m} km/h"
                    )
                }
            }

            Text(
                text = "Fuente: Open-Meteo",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun descripcionClima(codigo: Int): String {
    return when (codigo) {
        0 -> "Despejado"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55, 56, 57 -> "Llovizna"
        61, 63, 65, 66, 67 -> "Lluvia"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Chubascos de nieve"
        95, 96, 99 -> "Tormenta"
        else -> "Condición no disponible"
    }
}
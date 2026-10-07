package com.example.monitoreosilo.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun HomeScreen(
    usuario: Usuario,
    viewModel: SiloListViewModel,
    onVerSilos: () -> Unit,
    onVerAlertas: () -> Unit,
    idGranja: Long = usuario.idGranja
) {
    val context = LocalContext.current

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val silos by viewModel.silos.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val formatoNumero = remember {
        NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CL")
        ).apply {
            maximumFractionDigits = 1
        }
    }

    LaunchedEffect(idGranja) {
        viewModel.cargarSilos(idGranja)
    }

    val criticos = silos.count {
        it.estadoSilo == EstadoSilo.CRITICO
    }

    val advertencias = silos.count {
        it.estadoSilo == EstadoSilo.ADVERTENCIA
    }

    val alimentoTotal = silos.sumOf {
        it.nivelActual
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Hola, ${usuario.nombre.substringBefore(' ')}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text(
                    text = "El estado de la granja seleccionada, a mano.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        PermisoNotificaciones(
            onHabilitadas = {
                programadorAlertas.revisarAhora()
            }
        )

        Text(
            text = "Panorama de la granja",
            style = MaterialTheme.typography.titleLarge
        )

        AvisoSincronizacion(
            mensaje = error,
            cargando = cargando,
            onReintentar = {
                viewModel.cargarSilos(idGranja)
            },
            onCerrar = {
                viewModel.limpiarError()
            }
        )

        if (cargando) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (silos.isEmpty()) {
            Text(
                text = if (cargando) {
                    "Buscando los datos de los silos…"
                } else {
                    "Todavía no hay datos locales para mostrar. " +
                            "Actualiza con el servidor disponible."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ResumenInicioCard(
                    titulo = "Silos",
                    valor = silos.size.toString(),
                    modifier = Modifier.weight(1f)
                )

                ResumenInicioCard(
                    titulo = "Críticos",
                    valor = criticos.toString(),
                    modifier = Modifier.weight(1f),
                    destacar = criticos > 0
                )
            }

            ResumenInicioCard(
                titulo = "Alimento disponible",
                valor = "${formatoNumero.format(alimentoTotal)} kg",
                modifier = Modifier.fillMaxWidth()
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (criticos > 0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                )
            ) {
                Text(
                    text = when {
                        criticos > 0 ->
                            "$criticos silo(s) en nivel crítico. " +
                                    "Revisa las existencias y coordina la reposición."

                        advertencias > 0 ->
                            "$advertencias silo(s) en advertencia. " +
                                    "Conviene programar la reposición."

                        else ->
                            "Los silos registrados están en nivel normal."
                    },
                    color = if (criticos > 0) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(20.dp)
                )
            }

            Text(
                text = "Resumen calculado con los datos guardados en el teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Button(
            onClick = onVerSilos,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text("Ver silos")
        }

        OutlinedButton(
            onClick = onVerAlertas,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
        ) {
            Text("Revisar alertas")
        }

        TextButton(
            onClick = {
                viewModel.cargarSilos(idGranja)
            },
            enabled = !cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Actualizar datos")
        }
    }
}

@Composable
private fun ResumenInicioCard(
    titulo: String,
    valor: String,
    modifier: Modifier = Modifier,
    destacar: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                color = if (destacar) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}
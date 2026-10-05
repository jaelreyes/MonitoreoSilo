package com.example.monitoreosilo.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.ui.screen.LoginScreen
import com.example.monitoreosilo.ui.screen.SilosScreen
import com.example.monitoreosilo.ui.viewmodel.AppViewModelFactory
import com.example.monitoreosilo.ui.viewmodel.SesionViewModel
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import com.example.monitoreosilo.ui.screen.SiloDetailScreen
import com.example.monitoreosilo.ui.viewmodel.SiloDetailViewModel
import com.example.monitoreosilo.ui.screen.RegistrarMovimientoScreen
import com.example.monitoreosilo.ui.viewmodel.MovimientoViewModel
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val factory = AppViewModelFactory(context)

    // SesionViewModel se crea UNA vez acá arriba, y se comparte con toda la navegación
    val sesionViewModel: SesionViewModel = viewModel(factory = factory)
    val usuarioActual by sesionViewModel.usuarioActual.collectAsStateWithLifecycle()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // En Login no mostramos barras (todavía no hay sesión)
    val mostrarBarras = currentRoute != AppRoutes.LOGIN

    Scaffold(
        topBar = {
            if (mostrarBarras) {
                TopAppBar(title = { Text("Monitoreo de Silos") })
            }
        },
        bottomBar = {
            if (mostrarBarras && usuarioActual != null) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == AppRoutes.HOME,
                        onClick = { navController.navigate(AppRoutes.HOME) },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                        label = { Text("Inicio") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoutes.SILOS,
                        onClick = { navController.navigate(AppRoutes.SILOS) },
                        icon = { Icon(Icons.Default.List, contentDescription = "Silos") },
                        label = { Text("Silos") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == AppRoutes.ALERTAS,
                        onClick = { navController.navigate(AppRoutes.ALERTAS) },
                        icon = { Icon(Icons.Default.Notifications, contentDescription = "Alertas") },
                        label = { Text("Alertas") }
                    )

                    // Solo supervisores ven "Granjas"
                    if (usuarioActual?.rol == RolUsuario.SUPERVISOR) {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.GRANJAS,
                            onClick = { navController.navigate(AppRoutes.GRANJAS) },
                            icon = { Icon(Icons.Default.Agriculture, contentDescription = "Granjas") },
                            label = { Text("Granjas") }
                        )
                    }

                    // Solo jefatura ve "Resumen"
                    if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.RESUMEN,
                            onClick = { navController.navigate(AppRoutes.RESUMEN) },
                            icon = { Icon(Icons.Default.BarChart, contentDescription = "Resumen") },
                            label = { Text("Resumen") }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.LOGIN,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoutes.LOGIN) {
                LoginScreen(
                    viewModel = sesionViewModel,
                    onLoginExitoso = {
                        navController.navigate(AppRoutes.HOME) {
                            // Al loguear, borramos Login de la pila: no queremos volver ahí con "Atrás"
                            popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        }
                    }
                )
            }

            composable(AppRoutes.HOME) {
                PantallaEnConstruccion("Inicio - Bienvenido ${usuarioActual?.nombre ?: ""}")
            }

            composable(AppRoutes.SILOS) {
                val siloViewModel: SiloListViewModel = viewModel(factory = factory)
                usuarioActual?.let { usuario ->
                    SilosScreen(
                        viewModel = siloViewModel,
                        idGranja = usuario.idGranja,
                        onSiloClick = { idSilo ->
                            navController.navigate(AppRoutes.siloDetalle(idSilo))
                        }
                    )
                }
            }

            composable(
                route = AppRoutes.SILO_DETALLE,
                arguments = listOf(navArgument("idSilo") { type = NavType.LongType })
            ) { backStackEntry ->
                val idSilo = backStackEntry.arguments?.getLong("idSilo") ?: 0L
                val detailViewModel: SiloDetailViewModel = viewModel(factory = factory)
                SiloDetailScreen(
                    viewModel = detailViewModel,
                    idSilo = idSilo,
                    onRegistrarMovimiento = {
                        navController.navigate(AppRoutes.registrarMovimiento(idSilo))
                    }
                )
            }

            composable(
                route = AppRoutes.REGISTRAR_MOVIMIENTO,
                arguments = listOf(navArgument("idSilo") { type = NavType.LongType })
            ) { backStackEntry ->
                val idSilo = backStackEntry.arguments?.getLong("idSilo") ?: 0L
                val movimientoViewModel: MovimientoViewModel = viewModel(factory = factory)
                usuarioActual?.let { usuario ->
                    RegistrarMovimientoScreen(
                        viewModel = movimientoViewModel,
                        idSilo = idSilo,
                        idUsuario = usuario.id,
                        onMovimientoRegistrado = {
                            navController.popBackStack() // vuelve automático al Detalle de Silo
                        }
                    )
                }
            }

            composable(AppRoutes.ALERTAS) {
                PantallaEnConstruccion("Alertas")
            }

            composable(AppRoutes.GRANJAS) {
                PantallaEnConstruccion("Gestión de Granjas")
            }

            composable(AppRoutes.RESUMEN) {
                PantallaEnConstruccion("Resumen / Reportes")
            }
        }
    }
}

// Marcador temporal: lo iremos reemplazando pantalla por pantalla
@Composable
private fun PantallaEnConstruccion(nombre: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(nombre, style = MaterialTheme.typography.headlineSmall)
        Text("(pantalla en construcción)", style = MaterialTheme.typography.bodySmall)
    }
}
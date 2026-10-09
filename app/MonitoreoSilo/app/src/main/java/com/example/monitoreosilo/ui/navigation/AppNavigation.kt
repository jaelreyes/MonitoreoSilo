package com.example.monitoreosilo.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.ui.screen.*
import com.example.monitoreosilo.ui.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    idGranjaNotificacion: Long? = null,
    idSiloNotificacion: Long? = null,
    onNotificacionConsumida: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val colores = MaterialTheme.colorScheme

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val factory = remember(context) {
        AppViewModelFactory(context.applicationContext)
    }

    val sesionViewModel: SesionViewModel = viewModel(factory = factory)

    val usuarioActual by
    sesionViewModel.usuarioActual.collectAsStateWithLifecycle()

    val restaurandoSesion by
    sesionViewModel.restaurandoSesion.collectAsStateWithLifecycle()

    if (restaurandoSesion) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    var granjaElegida by rememberSaveable(usuarioActual?.id) {
        mutableStateOf<Long?>(null)
    }

    val puedeElegirGranja =
        usuarioActual?.rol == RolUsuario.SUPERVISOR ||
                usuarioActual?.rol == RolUsuario.JEFATURA

    val puedeRegistrarMovimiento =
        usuarioActual?.rol == RolUsuario.OPERARIO ||
                usuarioActual?.rol == RolUsuario.JEFATURA

    val idGranjaActiva =
        if (puedeElegirGranja) {
            granjaElegida ?: usuarioActual?.idGranja ?: 0L
        } else {
            usuarioActual?.idGranja ?: 0L
        }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val consumirNotificacion by rememberUpdatedState(
        onNotificacionConsumida
    )

    LaunchedEffect(usuarioActual?.id, idGranjaActiva) {
        val usuario = usuarioActual

        if (usuario == null || idGranjaActiva <= 0L) {
            programadorAlertas.cancelar()
        } else {
            programadorAlertas.programar(
                idUsuario = usuario.id,
                idGranja = idGranjaActiva
            )
        }
    }

    LaunchedEffect(
        idGranjaNotificacion,
        idSiloNotificacion,
        usuarioActual?.id,
        currentRoute
    ) {
        val idGranjaDestino = idGranjaNotificacion
            ?: return@LaunchedEffect

        val usuario = usuarioActual
            ?: return@LaunchedEffect

        if (
            currentRoute == null ||
            currentRoute == AppRoutes.LOGIN
        ) {
            return@LaunchedEffect
        }

        val puedeVerGranja =
            usuario.idGranja == idGranjaDestino ||
                    (usuario.rol == RolUsuario.SUPERVISOR ||
                            usuario.rol == RolUsuario.JEFATURA)

        if (puedeVerGranja && idGranjaDestino > 0L) {
            if (puedeElegirGranja) {
                granjaElegida = idGranjaDestino
            }

            navController.irAPrincipal(AppRoutes.ALERTAS)

            val idSiloDestino = idSiloNotificacion

            if (idSiloDestino != null && idSiloDestino > 0L) {
                navController.navigate(
                    AppRoutes.siloDetalle(idSiloDestino)
                ) {
                    launchSingleTop = true
                }
            }
        }

        consumirNotificacion()
    }

    LaunchedEffect(usuarioActual?.id, currentRoute) {
        if (
            usuarioActual == null &&
            currentRoute != null &&
            currentRoute != AppRoutes.LOGIN
        ) {
            navController.navigate(AppRoutes.LOGIN) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    val mostrarBarras =
        usuarioActual != null &&
                currentRoute != null &&
                currentRoute != AppRoutes.LOGIN

    val esDetalle =
        currentRoute == AppRoutes.SILO_DETALLE ||
                currentRoute == AppRoutes.REGISTRAR_MOVIMIENTO

    fun cerrarSesion() {
        programadorAlertas.cancelar()
        consumirNotificacion()
        granjaElegida = null
        sesionViewModel.cerrarSesion()

        navController.navigate(AppRoutes.LOGIN) {
            popUpTo(navController.graph.id) {
                inclusive = true
            }
            launchSingleTop = true
        }
    }

    Scaffold(
        containerColor = colores.background,
        topBar = {
            if (mostrarBarras) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Monitoreo de Silos",
                            style = MaterialTheme.typography.titleMedium
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colores.surface,
                        titleContentColor = colores.primary,
                        navigationIconContentColor = colores.primary,
                        actionIconContentColor = colores.onSurfaceVariant
                    ),
                    navigationIcon = {
                        if (esDetalle) {
                            IconButton(
                                onClick = {
                                    if (!navController.popBackStack()) {
                                        navController.irAPrincipal(
                                            AppRoutes.HOME
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector =
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver"
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { cerrarSesion() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Cerrar sesión"
                            )
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (mostrarBarras && !esDetalle) {
                NavigationBar(
                    containerColor = colores.surface,
                    tonalElevation = 0.dp
                ) {
                    AccesoInferior(
                        texto = "Inicio",
                        icono = Icons.Default.Home,
                        seleccionado = currentRoute == AppRoutes.HOME,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.HOME)
                        }
                    )

                    AccesoInferior(
                        texto = "Silos",
                        icono = Icons.Default.List,
                        seleccionado = currentRoute == AppRoutes.SILOS,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.SILOS)
                        }
                    )

                    AccesoInferior(
                        texto = "Alertas",
                        icono = Icons.Default.Notifications,
                        seleccionado = currentRoute == AppRoutes.ALERTAS,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.ALERTAS)
                        }
                    )

                    if (puedeElegirGranja) {
                        AccesoInferior(
                            texto = "Granjas",
                            icono = Icons.Default.Agriculture,
                            seleccionado = currentRoute == AppRoutes.GRANJAS,
                            onClick = {
                                navController.irAPrincipal(AppRoutes.GRANJAS)
                            }
                        )
                    }

                    if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                        AccesoInferior(
                            texto = "Resumen",
                            icono = Icons.Default.BarChart,
                            seleccionado = currentRoute == AppRoutes.RESUMEN,
                            onClick = {
                                navController.irAPrincipal(AppRoutes.RESUMEN)
                            }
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
                            popUpTo(AppRoutes.LOGIN) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(AppRoutes.HOME) {
                usuarioActual?.let { usuario ->
                    HomeScreen(
                        usuario = usuario,
                        onVerSilos = {
                            navController.irAPrincipal(AppRoutes.SILOS)
                        },
                        onVerAlertas = {
                            navController.irAPrincipal(AppRoutes.ALERTAS)
                        },
                        onVerGranjas = {
                            navController.irAPrincipal(AppRoutes.GRANJAS)
                        },
                        onVerResumen = {
                            navController.irAPrincipal(AppRoutes.RESUMEN)
                        }
                    )
                }
            }

            composable(AppRoutes.SILOS) {
                val siloViewModel: SiloListViewModel =
                    viewModel(factory = factory)

                if (usuarioActual != null) {
                    SilosScreen(
                        viewModel = siloViewModel,
                        idGranja = idGranjaActiva,
                        onSiloClick = { idSilo ->
                            navController.navigate(
                                AppRoutes.siloDetalle(idSilo)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(
                route = AppRoutes.SILO_DETALLE,
                arguments = listOf(
                    navArgument("idSilo") {
                        type = NavType.LongType
                    }
                )
            ) { entrada ->
                val idSilo = entrada.arguments
                    ?.getLong("idSilo") ?: 0L

                val detailViewModel: SiloDetailViewModel =
                    viewModel(factory = factory)

                if (usuarioActual != null && idSilo > 0L) {
                    SiloDetailScreen(
                        viewModel = detailViewModel,
                        idSilo = idSilo,
                        puedeRegistrarMovimiento = puedeRegistrarMovimiento,
                        onRegistrarMovimiento = {
                            navController.navigate(
                                AppRoutes.registrarMovimiento(idSilo)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(
                route = AppRoutes.REGISTRAR_MOVIMIENTO,
                arguments = listOf(
                    navArgument("idSilo") {
                        type = NavType.LongType
                    }
                )
            ) { entrada ->
                val idSilo = entrada.arguments
                    ?.getLong("idSilo") ?: 0L

                val movimientoViewModel: MovimientoViewModel =
                    viewModel(factory = factory)

                usuarioActual?.let { usuario ->
                    if (idSilo > 0L && puedeRegistrarMovimiento) {
                        RegistrarMovimientoScreen(
                            viewModel = movimientoViewModel,
                            idSilo = idSilo,
                            idUsuario = usuario.id,
                            onMovimientoRegistrado = {
                                navController.popBackStack()
                            }
                        )
                    } else {
                        MensajeAcceso("No tienes permiso para registrar movimientos.")
                    }
                }
            }

            composable(AppRoutes.ALERTAS) {
                val alertaViewModel: AlertaViewModel =
                    viewModel(factory = factory)

                if (usuarioActual != null) {
                    AlertasScreen(
                        viewModel = alertaViewModel,
                        idGranja = idGranjaActiva,
                        onSiloClick = { idSilo ->
                            navController.navigate(
                                AppRoutes.siloDetalle(idSilo)
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }
            }

            composable(AppRoutes.GRANJAS) {
                val granjaViewModel: GranjaViewModel =
                    viewModel(factory = factory)

                if (puedeElegirGranja) {
                    GranjasScreen(
                        viewModel = granjaViewModel,
                        idGranjaSeleccionada = idGranjaActiva,
                        onSeleccionarGranja = { idGranja ->
                            granjaElegida = idGranja
                            navController.irAPrincipal(AppRoutes.SILOS)
                        }
                    )
                } else {
                    MensajeAcceso(
                        "Esta sección requiere el rol supervisor o jefatura."
                    )
                }
            }

            composable(AppRoutes.RESUMEN) {
                val resumenViewModel: ResumenViewModel =
                    viewModel(factory = factory)

                if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                    ResumenScreen(
                        viewModel = resumenViewModel,
                        idGranja = idGranjaActiva
                    )
                } else {
                    MensajeAcceso(
                        "Esta sección requiere el rol jefatura."
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.AccesoInferior(
    texto: String,
    icono: ImageVector,
    seleccionado: Boolean,
    onClick: () -> Unit
) {
    val colores = MaterialTheme.colorScheme

    NavigationBarItem(
        selected = seleccionado,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icono,
                contentDescription = null
            )
        },
        label = {
            Text(
                text = texto,
                maxLines = 1
            )
        },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = colores.primary,
            selectedTextColor = colores.primary,
            indicatorColor = colores.primaryContainer,
            unselectedIconColor = colores.onSurfaceVariant,
            unselectedTextColor = colores.onSurfaceVariant
        )
    )
}

private fun NavHostController.irAPrincipal(ruta: String) {
    if (currentDestination?.route == ruta) return

    navigate(ruta) {
        popUpTo(AppRoutes.HOME) {
            inclusive = false
        }
        launchSingleTop = true
    }
}

@Composable
private fun MensajeAcceso(mensaje: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

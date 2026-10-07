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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.ui.screen.*
import com.example.monitoreosilo.ui.viewmodel.*
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(
    idGranjaNotificacion: Long? = null,
    idSiloNotificacion: Long? = null,
    onNotificacionConsumida: () -> Unit = {}
) {
    val navController = rememberNavController()
    val context = LocalContext.current

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val factory = remember(context) {
        AppViewModelFactory(context.applicationContext)
    }

    val sesionViewModel: SesionViewModel =
        viewModel(factory = factory)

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

    val idGranjaActiva =
        if (usuarioActual?.rol == RolUsuario.SUPERVISOR) {
            granjaElegida ?: usuarioActual?.idGranja ?: 0L
        } else {
            usuarioActual?.idGranja ?: 0L
        }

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

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val consumirNotificacion by rememberUpdatedState(
        onNotificacionConsumida
    )

    // Conservamos el destino hasta que exista una sesión
    // y el login haya terminado de navegar.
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
                    usuario.rol == RolUsuario.SUPERVISOR


        if (puedeVerGranja) {
            if (usuario.rol == RolUsuario.SUPERVISOR) {
                granjaElegida = idGranjaDestino
            }

            // Conservamos Alertas como pantalla a la que volver.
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

    val mostrarBarras =
        usuarioActual != null &&
                currentRoute != null &&
                currentRoute != AppRoutes.LOGIN

    val esDetalle =
        currentRoute == AppRoutes.SILO_DETALLE ||
                currentRoute == AppRoutes.REGISTRAR_MOVIMIENTO

    val tituloPantalla = when (currentRoute) {
        AppRoutes.HOME -> "Monitoreo de Silos"
        AppRoutes.SILOS -> "Silos"
        AppRoutes.ALERTAS -> "Alertas"
        AppRoutes.GRANJAS -> "Granjas"
        AppRoutes.RESUMEN -> "Resumen"
        AppRoutes.SILO_DETALLE -> "Detalle del silo"
        AppRoutes.REGISTRAR_MOVIMIENTO -> "Nuevo movimiento"
        else -> "Monitoreo de Silos"
    }

    // Si la sesión se pierde, regresar al login.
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

    Scaffold(
        topBar = {
            if (mostrarBarras) {
                TopAppBar(
                    title = {
                        Text(tituloPantalla)
                    },
                    navigationIcon = {
                        if (esDetalle) {
                            IconButton(
                                onClick = {
                                    navController.popBackStack()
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
                            onClick = {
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
            if (mostrarBarras) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == AppRoutes.HOME,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.HOME)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text("Inicio")
                        }
                    )

                    NavigationBarItem(
                        selected =
                            currentRoute == AppRoutes.SILOS || esDetalle,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.SILOS)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.List,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text("Silos")
                        }
                    )

                    NavigationBarItem(
                        selected = currentRoute == AppRoutes.ALERTAS,
                        onClick = {
                            navController.irAPrincipal(AppRoutes.ALERTAS)
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null
                            )
                        },
                        label = {
                            Text("Alertas")
                        }
                    )

                    if (usuarioActual?.rol == RolUsuario.SUPERVISOR) {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.GRANJAS,
                            onClick = {
                                navController.irAPrincipal(AppRoutes.GRANJAS)
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Agriculture,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text("Granjas")
                            }
                        )
                    }

                    if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                        NavigationBarItem(
                            selected = currentRoute == AppRoutes.RESUMEN,
                            onClick = {
                                navController.irAPrincipal(AppRoutes.RESUMEN)
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text("Resumen")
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
                val inicioViewModel: SiloListViewModel =
                    viewModel(factory = factory)

                usuarioActual?.let { usuario ->
                    HomeScreen(
                        usuario = usuario,
                        viewModel = inicioViewModel,
                        idGranja = idGranjaActiva,
                        onVerSilos = {
                            navController.irAPrincipal(AppRoutes.SILOS)
                        },
                        onVerAlertas = {
                            navController.irAPrincipal(AppRoutes.ALERTAS)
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
                val idSilo =
                    entrada.arguments?.getLong("idSilo") ?: 0L

                val detailViewModel: SiloDetailViewModel =
                    viewModel(factory = factory)

                if (usuarioActual != null) {
                    SiloDetailScreen(
                        viewModel = detailViewModel,
                        idSilo = idSilo,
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
                val idSilo =
                    entrada.arguments?.getLong("idSilo") ?: 0L

                val movimientoViewModel: MovimientoViewModel =
                    viewModel(factory = factory)

                usuarioActual?.let { usuario ->
                    RegistrarMovimientoScreen(
                        viewModel = movimientoViewModel,
                        idSilo = idSilo,
                        idUsuario = usuario.id,
                        onMovimientoRegistrado = {
                            navController.popBackStack()
                        }
                    )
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

                if (usuarioActual?.rol == RolUsuario.SUPERVISOR) {
                    GranjasScreen(
                        viewModel = granjaViewModel,
                        idGranjaSeleccionada = idGranjaActiva,
                        onSeleccionarGranja = { idGranja ->
                            granjaElegida = idGranja
                            navController.irAPrincipal(AppRoutes.SILOS)
                        }
                    )
                } else {
                    PantallaEnConstruccion(
                        "Esta sección requiere el rol supervisor"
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
                    Text(
                        text = "Esta sección requiere el rol jefatura",
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    }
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
private fun PantallaEnConstruccion(nombre: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = nombre,
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "(pantalla en construcción)",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
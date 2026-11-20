package com.example.monitoreosilo.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.vectorResource
import com.example.monitoreosilo.R
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.ui.screen.*
import com.example.monitoreosilo.ui.viewmodel.*

private const val RUTA_NUEVO_MOVIMIENTO = "nuevo_movimiento"

private const val RUTA_CONFIRMAR_MOVIMIENTO = "confirmar_movimiento/{idSilo}"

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
    val iconoSilo = ImageVector.vectorResource(R.drawable.ic_silo)
    val iconoGranja = ImageVector.vectorResource(R.drawable.ic_granja)
    val configuracion = LocalConfiguration.current
    val horizontal = configuracion.screenWidthDp > configuracion.screenHeightDp
    val mensajes = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var guardandoMovimiento by remember { mutableStateOf(false) }

    val programadorAlertas = remember(context) {
        ProgramadorAlertas(context.applicationContext)
    }

    val factory = remember(context) {
        AppViewModelFactory(context.applicationContext)
    }

    val sesionViewModel: SesionViewModel = viewModel(factory = factory)


    val siloAdminViewModel: SiloAdminViewModel =
        viewModel(factory = factory)

    val mensajeAdmin by
    siloAdminViewModel.mensaje.collectAsStateWithLifecycle()

    val errorAdmin by
    siloAdminViewModel.error.collectAsStateWithLifecycle()


    LaunchedEffect(mensajeAdmin, errorAdmin) {
        val texto = mensajeAdmin ?: errorAdmin

        if (texto != null) {
            mensajes.showSnackbar(
                message = texto,
                withDismissAction = true
            )

            siloAdminViewModel.limpiarMensajes()
        }
    }


    val usuarioActual by
    sesionViewModel.usuarioActual.collectAsStateWithLifecycle()

    val sesionVencida by
    sesionViewModel.sesionVencida.collectAsStateWithLifecycle()

    // Cada usuario empieza con un menú cerrado, incluida la vuelta al login.
    val drawerState = key(usuarioActual?.id) {
        rememberDrawerState(DrawerValue.Closed)
    }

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
        usuarioActual?.rol == RolUsuario.OPERARIO


    val puedeAdministrarSilos =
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
        currentRoute == RUTA_NUEVO_MOVIMIENTO ||
                currentRoute == AppRoutes.SILO_DETALLE ||
                currentRoute == AppRoutes.REGISTRAR_MOVIMIENTO ||
                currentRoute == RUTA_CONFIRMAR_MOVIMIENTO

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

    DrawerConSesion(
        activo = mostrarBarras && !sesionVencida,
        drawerState = drawerState,
        gesturesEnabled = mostrarBarras && !esDetalle,
        drawerContent = {
            if (mostrarBarras) {
                ModalDrawerSheet(modifier = Modifier.widthIn(max = 320.dp)) {
                    Column(
                        modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Monitoreo de Silos", style = MaterialTheme.typography.titleLarge,
                            color = colores.primary, modifier = Modifier.padding(vertical = 12.dp))
                        Text(usuarioActual?.nombre.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        Text(when (usuarioActual?.rol) {
                            RolUsuario.OPERARIO -> "Operario"
                            RolUsuario.SUPERVISOR -> "Supervisor"
                            RolUsuario.JEFATURA -> "Jefatura"
                            else -> ""
                        }, color = colores.onSurfaceVariant)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        val opciones = buildList {
                            add(Triple(AppRoutes.HOME, "Inicio", Icons.Default.Home))
                            if (puedeRegistrarMovimiento)
                                add(Triple(RUTA_NUEVO_MOVIMIENTO, "Nuevo movimiento", Icons.Default.AddCircleOutline))
                            add(Triple(AppRoutes.SILOS, "Silos", iconoSilo))
                            add(Triple(AppRoutes.ALERTAS, "Alertas", Icons.Default.Notifications))
                            if (puedeElegirGranja) add(Triple(AppRoutes.GRANJAS, "Granjas", iconoGranja))
                            if (usuarioActual?.rol == RolUsuario.JEFATURA)
                                add(Triple(AppRoutes.RESUMEN, "Resumen y reportes", Icons.Default.BarChart))
                        }
                        opciones.forEach { (ruta, etiqueta, icono) ->
                            NavigationDrawerItem(
                                selected = currentRoute == ruta,
                                label = { Text(etiqueta) },
                                icon = { Icon(icono, contentDescription = null) },
                                onClick = {
                                    scope.launch {
                                        drawerState.close()
                                        navController.irAPrincipal(ruta)
                                    }
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                        NavigationDrawerItem(
                            selected = false,
                            label = { Text("Cerrar sesión") },
                            icon = { Icon(Icons.Default.Logout, contentDescription = null) },
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                    cerrarSesion()
                                }
                            }
                        )
                    }
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(mensajes) },
            containerColor = colores.background,
            topBar = {
                if (mostrarBarras) {
                    if (horizontal) {
                        Surface(
                            color = colores.surface,
                            modifier = Modifier.windowInsetsPadding(
                                WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = !guardandoMovimiento,
                                    onClick = {
                                        if (esDetalle) {
                                            if (!navController.popBackStack()) navController.irAPrincipal(AppRoutes.HOME)
                                        } else scope.launch { drawerState.open() }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (esDetalle) Icons.AutoMirrored.Filled.ArrowBack else Icons.Default.Menu,
                                        contentDescription = if (esDetalle) "Volver" else "Abrir menú",
                                        tint = colores.primary
                                    )
                                }
                                Text(
                                    text = "Monitoreo de Silos",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colores.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { cerrarSesion() }) {
                                    Icon(Icons.Default.Logout, contentDescription = "Cerrar sesión", tint = colores.primary)
                                }
                            }
                        }
                    } else {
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
                                        enabled = !guardandoMovimiento,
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
                                } else {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Default.Menu, contentDescription = "Abrir menú")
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
                }
            },
            bottomBar = {
                if (mostrarBarras && !esDetalle && !horizontal) {
                    NavigationBar(
                        containerColor = colores.surface,
                        tonalElevation = 0.dp
                    ) {
                        AccesoInferior(
                            texto = "Inicio",
                            icono = Icons.Default.Home,
                            seleccionado = currentRoute == AppRoutes.HOME,
                            onClick = { navController.irAPrincipal(AppRoutes.HOME) }
                        )
                        when (usuarioActual?.rol) {
                            RolUsuario.OPERARIO -> AccesoInferior(
                                texto = "Silos", icono = iconoSilo,
                                seleccionado = currentRoute == AppRoutes.SILOS,
                                onClick = { navController.irAPrincipal(AppRoutes.SILOS) }
                            )
                            RolUsuario.SUPERVISOR -> AccesoInferior(
                                texto = "Granjas", icono = iconoGranja,
                                seleccionado = currentRoute == AppRoutes.GRANJAS || currentRoute == AppRoutes.SILOS,
                                onClick = { navController.irAPrincipal(AppRoutes.GRANJAS) }
                            )
                            RolUsuario.JEFATURA -> AccesoInferior(
                                texto = "Resumen", icono = Icons.Default.BarChart,
                                seleccionado = currentRoute == AppRoutes.RESUMEN,
                                onClick = { navController.irAPrincipal(AppRoutes.RESUMEN) }
                            )
                            else -> Unit
                        }
                        AccesoInferior(
                            texto = "Alertas",
                            icono = Icons.Default.Notifications,
                            seleccionado = currentRoute == AppRoutes.ALERTAS,
                            onClick = { navController.irAPrincipal(AppRoutes.ALERTAS) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (!sesionVencida) {
                        NavHost(
                            navController = navController,
                            startDestination = AppRoutes.LOGIN,
                            modifier = Modifier.weight(1f).fillMaxWidth()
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
                                        },
                                        onNuevoMovimiento = {
                                            if (puedeRegistrarMovimiento) navController.navigate(RUTA_NUEVO_MOVIMIENTO) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                }
                            }

                            composable(RUTA_NUEVO_MOVIMIENTO) {
                                val seleccionViewModel: SeleccionMovimientoViewModel = viewModel(factory = factory)
                                val usuario = usuarioActual
                                if (usuario != null && puedeRegistrarMovimiento) {
                                    SeleccionMovimientoScreen(
                                        viewModel = seleccionViewModel,
                                        usuario = usuario,
                                        idGranjaInicial = idGranjaActiva,
                                        onContinuar = { idGranja, idSilo ->
                                            if (puedeElegirGranja) granjaElegida = idGranja
                                            navController.navigate(AppRoutes.registrarMovimiento(idSilo)) {
                                                launchSingleTop = true
                                            }
                                        }
                                    )
                                } else {
                                    MensajeAcceso("Solo operarios pueden registrar movimientos.")
                                }
                            }

                            composable(AppRoutes.SILOS) {
                                val granjaViewModel: GranjaViewModel = viewModel(factory = factory)
                                val granjas by granjaViewModel.granjas.collectAsStateWithLifecycle()
                                val errorGranjas by granjaViewModel.error.collectAsStateWithLifecycle()
                                val cargandoGranjas by granjaViewModel.cargando.collectAsStateWithLifecycle()
                                LaunchedEffect(granjaViewModel, usuarioActual?.id) {
                                    if (usuarioActual != null) granjaViewModel.cargarGranjas()
                                }
                                val siloViewModel: SiloListViewModel =
                                    viewModel(factory = factory)
                                var mostrarFormularioCrearSilo by rememberSaveable {
                                    mutableStateOf(false)
                                }
                                var idSiloEnEdicion by rememberSaveable {
                                    mutableStateOf<Long?>(null)
                                }
                                val silosActuales by siloViewModel.silos.collectAsStateWithLifecycle()
                                val siloEnEdicion = silosActuales.firstOrNull {
                                    it.id == idSiloEnEdicion && it.idGranja == idGranjaActiva
                                }
                                val guardandoSilo by siloAdminViewModel.cargando.collectAsStateWithLifecycle()

                                if (mostrarFormularioCrearSilo && puedeAdministrarSilos && idGranjaActiva > 0L) {
                                    FormularioCrearSilo(
                                        idGranja = idGranjaActiva,
                                        guardando = guardandoSilo,
                                        onCancelar = { mostrarFormularioCrearSilo = false },
                                        onGuardar = { codigo, alimento, capacidad, nivel ->
                                            siloAdminViewModel.crearSilo(
                                                idGranja = idGranjaActiva,
                                                codigo = codigo,
                                                tipoAlimento = alimento,
                                                capacidadTotal = capacidad,
                                                nivelActual = nivel
                                            )
                                            mostrarFormularioCrearSilo = false
                                        }
                                    )
                                }

                                if (siloEnEdicion != null && puedeAdministrarSilos) {
                                    FormularioEditarSilo(
                                        idSilo = siloEnEdicion.id,
                                        codigoInicial = siloEnEdicion.codigo,
                                        alimentoInicial = siloEnEdicion.tipoAlimento.orEmpty(),
                                        capacidadInicial = siloEnEdicion.capacidadTotal,
                                        nivelActual = siloEnEdicion.nivelActual,
                                        guardando = guardandoSilo,
                                        onCancelar = { idSiloEnEdicion = null },
                                        onGuardar = { codigo, alimento, capacidad ->
                                            siloAdminViewModel.actualizarSilo(
                                                id = siloEnEdicion.id,
                                                idGranja = siloEnEdicion.idGranja,
                                                codigo = codigo,
                                                tipoAlimento = alimento,
                                                capacidadTotal = capacidad
                                            )
                                            idSiloEnEdicion = null
                                        }
                                    )
                                }

                                if (usuarioActual != null) {
                                    SilosScreen(
                                        viewModel = siloViewModel,
                                        idGranja = idGranjaActiva,

                                        // Permisos exclusivos de JEFATURA
                                        puedeAdministrarSilos = puedeAdministrarSilos,

                                        // Datos de las granjas
                                        granjas = granjas,
                                        errorGranjas = errorGranjas,
                                        cargandoGranjas = cargandoGranjas,

                                        // Actualizar granjas
                                        onActualizarGranjas = {
                                            granjaViewModel.cargarGranjas()
                                        },

                                        // Cerrar errores de granjas
                                        onCerrarErrorGranjas = {
                                            granjaViewModel.limpiarError()
                                        },

                                        // Selección de granja
                                        puedeElegirGranja = puedeElegirGranja,

                                        onSeleccionarGranja = { idGranja ->
                                            if (puedeElegirGranja) {
                                                granjaElegida = idGranja
                                                mostrarFormularioCrearSilo = false
                                                idSiloEnEdicion = null
                                            }
                                        },

                                        // Abrir detalle del silo
                                        onSiloClick = { idSilo ->
                                            navController.navigate(
                                                AppRoutes.siloDetalle(idSilo)
                                            ) {
                                                launchSingleTop = true
                                            }
                                        },


                                        onCrearSilo = {
                                            if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                                                mostrarFormularioCrearSilo = true
                                            }
                                        },


                                        onEditarSilo = { idSilo ->
                                            if (puedeAdministrarSilos && !guardandoSilo) {
                                                mostrarFormularioCrearSilo = false
                                                idSiloEnEdicion = idSilo
                                            }
                                        },

                                        // ELIMINAR SILO - SOLO JEFATURA
                                        onEliminarSilo = { idSilo ->
                                            if (usuarioActual?.rol == RolUsuario.JEFATURA) {
                                                siloAdminViewModel.eliminarSilo(idSilo)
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
                                        onVerSeguimiento = { navController.navigate("seguimiento/$idSilo") { launchSingleTop = true } },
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

                                val idReposicionInicial = remember(entrada) {
                                    entrada.savedStateHandle.get<Long>("reposicion_inicial")
                                        ?: navController.previousBackStackEntry?.savedStateHandle
                                            ?.remove<Long>("reposicion_para_recibir")?.also {
                                                entrada.savedStateHandle["reposicion_inicial"] = it
                                            }
                                }
                                val movimientoViewModel: MovimientoViewModel =
                                    viewModel(factory = factory)

                                usuarioActual?.let { usuario ->
                                    if (idSilo > 0L && puedeRegistrarMovimiento) {
                                        RegistrarMovimientoScreen(
                                            viewModel = movimientoViewModel,
                                            idSilo = idSilo,
                                            idUsuario = usuario.id,
                                            idReposicionInicial = idReposicionInicial,
                                            onConfirmarMovimiento = {
                                                navController.navigate("confirmar_movimiento/$idSilo") {
                                                    launchSingleTop = true
                                                }
                                            }
                                        )
                                    } else {
                                        MensajeAcceso("No tienes permiso para registrar movimientos.")
                                    }
                                }
                            }

                            composable(
                                route = RUTA_CONFIRMAR_MOVIMIENTO,
                                arguments = listOf(navArgument("idSilo") { type = NavType.LongType })
                            ) { entrada ->
                                val idSilo = entrada.arguments?.getLong("idSilo") ?: 0L
                                val formularioEntry = remember(entrada) {
                                    navController.getBackStackEntry(AppRoutes.registrarMovimiento(idSilo))
                                }
                                val movimientoViewModel: MovimientoViewModel = viewModel(
                                    viewModelStoreOwner = formularioEntry, factory = factory
                                )
                                val guardando by movimientoViewModel.guardando.collectAsStateWithLifecycle()
                                SideEffect { guardandoMovimiento = guardando }
                                DisposableEffect(entrada) { onDispose { guardandoMovimiento = false } }
                                if (usuarioActual != null && puedeRegistrarMovimiento && idSilo > 0L) {
                                    ConfirmarMovimientoScreen(
                                        viewModel = movimientoViewModel,
                                        onVolverEditar = { navController.popBackStack() },
                                        onMovimientoRegistrado = {
                                            val codigo = movimientoViewModel.silo.value
                                                ?.takeIf { it.id == idSilo }?.codigo ?: "silo #$idSilo"
                                            if (!navController.popBackStack(AppRoutes.siloDetalle(idSilo), false)) {
                                                navController.navigate(AppRoutes.siloDetalle(idSilo)) {
                                                    popUpTo(AppRoutes.HOME) { inclusive = false }
                                                    launchSingleTop = true
                                                }
                                            }
                                            scope.launch {
                                                mensajes.showSnackbar("Movimiento registrado en $codigo.",
                                                    withDismissAction = true, duration = SnackbarDuration.Short)
                                            }
                                        }
                                    )
                                } else {
                                    MensajeAcceso("No tienes permiso para registrar movimientos.")
                                }
                            }

                            composable("seguimiento/{idSilo}", arguments = listOf(navArgument("idSilo") { type = NavType.LongType })) { entrada ->
                                val idSilo = entrada.arguments?.getLong("idSilo") ?: 0L
                                val usuario = usuarioActual
                                val seguimientoViewModel: SeguimientoViewModel = viewModel(factory = factory)
                                if (usuario != null && idSilo > 0) SeguimientoScreen(
                                    seguimientoViewModel, idSilo, usuario.rol,
                                    onRegistrarRecepcion = if (puedeRegistrarMovimiento) ({ idReposicion: Long ->
                                        entrada.savedStateHandle["reposicion_para_recibir"] = idReposicion
                                        navController.navigate(AppRoutes.registrarMovimiento(idSilo)) { launchSingleTop = true }
                                    }) else null
                                )
                            }
                            composable(AppRoutes.ALERTAS) {
                                val alertaViewModel: AlertaViewModel =
                                    viewModel(factory = factory)

                                if (usuarioActual != null) {
                                    AlertasScreen(
                                        puedeMarcarLeida = usuarioActual?.rol != RolUsuario.JEFATURA,
                                        viewModel = alertaViewModel,
                                        idGranja = idGranjaActiva,
                                        puedeElegirGranja = puedeElegirGranja,
                                        onSeleccionarGranja = { idGranja ->
                                            if (puedeElegirGranja) granjaElegida = idGranja
                                        },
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
                style = MaterialTheme.typography.labelSmall,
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

// En login no se compone el Drawer: ninguna capa modal intercepta sus toques.
@Composable
private fun DrawerConSesion(
    activo: Boolean,
    drawerState: DrawerState,
    gesturesEnabled: Boolean,
    drawerContent: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    if (activo) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = gesturesEnabled,
            drawerContent = drawerContent,
            content = content
        )
    } else {
        content()
    }
}

@Composable
private fun FormularioCrearSilo(
    idGranja: Long,
    guardando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (String, String, Double, Double) -> Unit
) {
    var codigo by rememberSaveable(idGranja) { mutableStateOf("") }
    var alimento by rememberSaveable(idGranja) { mutableStateOf("") }
    var capacidadTexto by rememberSaveable(idGranja) { mutableStateOf("") }
    var nivelTexto by rememberSaveable(idGranja) { mutableStateOf("") }
    var mostrarErrores by rememberSaveable(idGranja) { mutableStateOf(false) }

    val capacidad = capacidadTexto.trim().replace(',', '.').toDoubleOrNull()
    val nivel = nivelTexto.trim().replace(',', '.').toDoubleOrNull()
    val codigoValido = codigo.trim().isNotEmpty()
    val alimentoValido = alimento.trim().isNotEmpty()
    val capacidadValida = capacidad != null && capacidad.isFinite() && capacidad > 0.0
    val nivelValido = nivel != null && nivel.isFinite() && nivel >= 0.0 &&
            capacidadValida && nivel <= capacidad!!
    val formularioValido = codigoValido && alimentoValido && capacidadValida && nivelValido

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text("Crear nuevo silo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Granja seleccionada: #$idGranja", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it },
                    label = { Text("Código del silo") },
                    placeholder = { Text("Ej.: SILO-005") },
                    singleLine = true,
                    isError = mostrarErrores && !codigoValido,
                    supportingText = if (mostrarErrores && !codigoValido) {
                        { Text("Ingresa un código.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alimento,
                    onValueChange = { alimento = it },
                    label = { Text("Tipo de alimento") },
                    placeholder = { Text("Ej.: Maíz") },
                    singleLine = true,
                    isError = mostrarErrores && !alimentoValido,
                    supportingText = if (mostrarErrores && !alimentoValido) {
                        { Text("Ingresa el tipo de alimento.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacidadTexto,
                    onValueChange = { capacidadTexto = it },
                    label = { Text("Capacidad total (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = mostrarErrores && !capacidadValida,
                    supportingText = if (mostrarErrores && !capacidadValida) {
                        { Text("Debe ser un número mayor que cero.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nivelTexto,
                    onValueChange = { nivelTexto = it },
                    label = { Text("Nivel actual (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = mostrarErrores && !nivelValido,
                    supportingText = if (mostrarErrores && !nivelValido) {
                        { Text("Debe estar entre 0 y la capacidad total.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !guardando,
                onClick = {
                    mostrarErrores = true
                    if (formularioValido) {
                        onGuardar(codigo.trim(), alimento.trim(), capacidad!!, nivel!!)
                    }
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(enabled = !guardando, onClick = onCancelar) {
                Text("Cancelar")
            }
        }
    )
}


@Composable
private fun FormularioEditarSilo(
    idSilo: Long,
    codigoInicial: String,
    alimentoInicial: String,
    capacidadInicial: Double,
    nivelActual: Double,
    guardando: Boolean,
    onCancelar: () -> Unit,
    onGuardar: (String, String, Double) -> Unit
) {
    var codigo by rememberSaveable(idSilo) { mutableStateOf(codigoInicial) }
    var alimento by rememberSaveable(idSilo) { mutableStateOf(alimentoInicial) }
    var capacidadTexto by rememberSaveable(idSilo) {
        mutableStateOf(capacidadInicial.toString())
    }
    var mostrarErrores by rememberSaveable(idSilo) { mutableStateOf(false) }

    val capacidad = capacidadTexto.trim().replace(',', '.').toDoubleOrNull()
    val codigoValido = codigo.isNotBlank()
    val alimentoValido = alimento.isNotBlank()
    val capacidadValida = capacidad != null && capacidad.isFinite() &&
            capacidad > 0.0 && capacidad >= nivelActual
    val formularioValido = codigoValido && alimentoValido && capacidadValida

    AlertDialog(
        onDismissRequest = { if (!guardando) onCancelar() },
        title = { Text("Editar silo") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Silo #$idSilo", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = codigo,
                    onValueChange = { codigo = it },
                    label = { Text("Código del silo") },
                    singleLine = true,
                    isError = mostrarErrores && !codigoValido,
                    supportingText = if (mostrarErrores && !codigoValido) {
                        { Text("Ingresa un código.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = alimento,
                    onValueChange = { alimento = it },
                    label = { Text("Tipo de alimento") },
                    singleLine = true,
                    isError = mostrarErrores && !alimentoValido,
                    supportingText = if (mostrarErrores && !alimentoValido) {
                        { Text("Ingresa el tipo de alimento.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = capacidadTexto,
                    onValueChange = { capacidadTexto = it },
                    label = { Text("Capacidad total (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = mostrarErrores && !capacidadValida,
                    supportingText = if (mostrarErrores && !capacidadValida) {
                        { Text("La capacidad debe ser mayor que cero y no menor al nivel actual.") }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Nivel actual: $nivelActual kg (se modifica mediante movimientos)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !guardando,
                onClick = {
                    mostrarErrores = true
                    if (formularioValido) {
                        onGuardar(codigo.trim(), alimento.trim(), capacidad!!)
                    }
                }
            ) { Text("Guardar cambios") }
        },
        dismissButton = {
            TextButton(enabled = !guardando, onClick = onCancelar) {
                Text("Cancelar")
            }
        }
    )
}

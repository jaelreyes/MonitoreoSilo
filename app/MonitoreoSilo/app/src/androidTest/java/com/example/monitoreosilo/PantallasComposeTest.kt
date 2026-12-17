package com.example.monitoreosilo

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.navigation.compose.*
import com.example.monitoreosilo.ui.navigation.NavegacionAdmin
import com.example.monitoreosilo.ui.theme.MonitoreoSiloTheme
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.model.*
import com.example.monitoreosilo.network.*
import com.example.monitoreosilo.notificaciones.GestorNotificaciones
import com.example.monitoreosilo.repository.*
import com.example.monitoreosilo.ui.screen.*
import com.example.monitoreosilo.ui.viewmodel.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.*
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import retrofit2.Response
import java.text.NumberFormat
import java.time.LocalDateTime
import java.util.Locale
import kotlinx.coroutines.flow.first

@RunWith(AndroidJUnit4::class)
class PantallasComposeTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val api = ApiInterfazPrueba()
    private lateinit var db: AppDatabase
    private val silos get() = SiloRepository(db.siloDao(), api)
    private val granjas get() = GranjaRepository(db.granjaDao(), api)
    private val movimientos get() = MovimientoRepository(db.movimientoDao(), api)
    private val seguimiento get() = SeguimientoRepository(db.seguimientoDao(), api)

    @Before fun preparar() {
        db = Room.inMemoryDatabaseBuilder(ui.activity, AppDatabase::class.java).build()
    }

    @After fun cerrar() {
        ui.activityRule.scenario.close()
        db.close()
    }

    private inline fun <reified T : ViewModel> modelo(crossinline construir: () -> T): T =
        ui.runOnUiThread {
            ViewModelProvider(ui.activity, viewModelFactory { initializer { construir() } })[T::class.java]
        }

    private fun mostrar(contenido: @Composable () -> Unit) {
        ui.setContent { MaterialTheme { contenido() } }
    }

    private fun texto(valor: String) = ui.onNodeWithText(valor)
    private fun esperar(valor: String) {
        ui.waitUntil(10_000) { ui.onAllNodesWithText(valor).fetchSemanticsNodes().isNotEmpty() }
    }

    private val cuentas get() = CuentaRepository(CuentasSimuladas())

    private fun sesionPrueba(): SesionViewModel {
        val contexto = object : ContextWrapper(ui.activity.applicationContext) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                baseContext.getSharedPreferences("ui_navegacion", mode)
        }
        return modelo { SesionViewModel(db.usuarioDao(), api, contexto) }
    }

    private fun revisar(nombre: String) {
        ui.waitForIdle()
        if (androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("vistaEft") != "true") return
        val captura = ui.onRoot().captureToImage().asAndroidBitmap()
        val mini = android.graphics.Bitmap.createScaledBitmap(captura, 350, 350 * captura.height / captura.width, true)
        ui.activity.cacheDir.resolve("vista-$nombre.png").outputStream().use {
            mini.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun abrir(nombre: String) {
        esperar(nombre)
        texto(nombre).performScrollTo().performClick()
        ui.waitForIdle()
    }

    private fun volver(sistema: Boolean) {
        if (sistema) ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }
        else ui.onNodeWithContentDescription("Volver").assertIsDisplayed().performClick()
        ui.waitForIdle()
    }

    @Test fun copiarCodigoSensibleSinCerrarDialogo() {
        val vm = modelo { UsuarioAdminViewModel(cuentas) }
        mostrar { UsuarioAdminScreen(vm, 90, true) {} }
        abrir("Generar código")
        texto("Confirmar").performClick()
        esperar("Código de un solo uso")
        texto("Copiar código").assertIsDisplayed()
        // Solo escribir en el portapapeles del emulador de ensayo.
        if (android.os.Build.HARDWARE == "ranchu" &&
            androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("eftPortapapeles") == "true") {
            texto("Copiar código").performClick()
            esperar("Código copiado")
            ui.runOnIdle {
                val gestor = checkNotNull(ui.activity.getSystemService(android.content.ClipboardManager::class.java))
                val clip = checkNotNull(gestor.primaryClip)
                Assert.assertTrue(clip.description.extras?.getBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE) == true)
                Assert.assertTrue(clip.itemCount == 1 && clip.getItemAt(0).text.toString() == "simulado")
            }
            texto("Código de un solo uso").assertIsDisplayed()
        }
        texto("Cerrar").performClick()
        texto("Código de un solo uso").assertDoesNotExist()
    }

    @Test fun navegacionAdministrativaConFlechaYAtras() {
        val sesion = sesionPrueba()
        val factory = viewModelFactory {
            initializer { UsuarioAdminViewModel(cuentas) }
            initializer { PerfilViewModel(cuentas) }
        }
        val admin = Usuario(90, "12345678-5", "María Soto", RolUsuario.ADMINISTRADOR, 1)
        ui.setContent { MonitoreoSiloTheme { NavegacionAdmin(admin, factory, sesion) } }
        esperar("Gestión del sistema")
        ui.onNodeWithContentDescription("Volver").assertDoesNotExist()
        revisar("admin")
        abrir("Solicitudes pendientes")
        esperar("Estado · PENDIENTE")
        abrir("Revisar y aprobar")
        esperar("Aprobar cuenta")
        revisar("aprobar")
        abrir("Aprobar y activar")
        esperar("Selecciona una granja válida")
        abrir("Granja · Seleccionar")
        texto("Central").performClick()
        texto("Granja · Central").assertExists()
        volver(true)
        esperar("Estado · PENDIENTE")
        volver(false)
        abrir("Usuarios")
        esperar("Revisar y aprobar")
        revisar("usuarios")
        abrir("Nuevo usuario")
        esperar("Guardar usuario")
        revisar("nuevo")
        volver(false)
        esperar("Estado · Todos")
        abrir("Editar")
        esperar("Editar usuario")
        revisar("editar")
        volver(true)
        volver(true)
        abrir("Recuperaciones")
        esperar("Generar código")
        revisar("solicitudes")
        abrir("Generar código")
        texto("Cancelar").performClick()
        volver(false)
        abrir("Mi perfil")
        esperar("Guardar nombre")
        revisar("perfil")
        abrir("Cambiar contraseña")
        texto("Cancelar").performClick()
        revisar("clave")
        volver(true)
        esperar("Cerrar sesión")
        ui.onNodeWithContentDescription("Volver").assertDoesNotExist()
    }

    @Test fun volverAlLoginDesdeRegistroYRecuperacion() {
        val sesion = sesionPrueba()
        val registro = modelo { RegistroViewModel(cuentas) }
        val recuperar = modelo { RecuperacionViewModel(cuentas) }
        ui.setContent {
            MonitoreoSiloTheme {
                val nav = rememberNavController()
                NavHost(nav, "login") {
                    composable("login") {
                        LoginScreen(sesion, { nav.navigate("registro") }, { nav.navigate("recuperar") }) {}
                    }
                    composable("registro") { RegistroScreen(registro) { nav.popBackStack() } }
                    composable("recuperar") { RecuperacionScreen(recuperar) { nav.popBackStack() } }
                }
            }
        }
        esperar("Ingresar")
        revisar("login")
        abrir("Registrarse")
        esperar("Solicitar cuenta")
        revisar("registro")
        volver(false)
        abrir("¿Olvidaste tu contraseña?")
        esperar("Solicitar recuperación")
        revisar("recuperar")
        abrir("Ya tengo un código")
        esperar("Restablecer contraseña")
        revisar("codigo")
        volver(true)
        esperar("Ingresar")
        texto("Restablecer contraseña").assertDoesNotExist()
    }

    @Test fun cerrarAdministracionImpideVolverConAtras() {
        val servicio = object : SiloApiService by api {
            override suspend fun logout(authorization: String) = retrofit2.Response.success<Unit>(204, null)
        }
        val contexto = object : ContextWrapper(ui.activity.applicationContext) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                baseContext.getSharedPreferences("ui_salida", mode)
        }
        val sesion = modelo { SesionViewModel(db.usuarioDao(), servicio, contexto) }
        var salio = false
        ui.runOnUiThread {
            ui.activity.onBackPressedDispatcher.addCallback(ui.activity,
                object : androidx.activity.OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() { salio = true }
                })
        }
        api.acceso.complete(retrofit2.Response.success(UsuarioDto(90, "12345678-5", "Admin local",
            "ADMINISTRADOR", 1, java.util.UUID.randomUUID().toString())))
        ui.setContent { MonitoreoSiloTheme { com.example.monitoreosilo.ui.navigation.AppNavigation() } }
        esperar("Ingresar")
        ui.runOnIdle { sesion.iniciarSesion("12345678-5", java.util.UUID.randomUUID().toString()) }
        esperar("Gestión del sistema")
        abrir("Cerrar sesión")
        esperar("Ingresar")
        volver(true)
        ui.runOnIdle {
            Assert.assertTrue(salio)
            Assert.assertNull(sesion.usuarioActual.value)
            Assert.assertNull(CredencialApi.token())
        }
        texto("Gestión del sistema").assertDoesNotExist()
    }

    @Test fun sincronizarRetiraSoloBajasDeLaGranjaConsultada() = kotlinx.coroutines.runBlocking {
        val anterior = Silo(8, 1, "Baja externa", 100.0, 30.0, EstadoSilo.NORMAL, LocalDateTime.now())
        db.siloDao().insertarSilos(listOf(anterior, anterior.copy(id = 9, idGranja = 2)))
        silos.sincronizarSilosPorGranja(1).getOrThrow()
        assertEquals(listOf(7L), db.siloDao().obtenerSilosPorGranja(1).first().map { it.id })
        Assert.assertTrue(db.siloDao().existeSilo(9))
    }

    @Test fun altaSiloConservaDatosEnErrorYCierraSoloConExito() {
        val pendiente = kotlinx.coroutines.CompletableDeferred<Response<SiloDto>>()
        val servicio = object : SiloApiService by api {
            var solicitudes = 0
            override suspend fun crearSilo(datos: NuevoSiloRequest) =
                if (++solicitudes == 1) pendiente.await() else Response.success(api.silo)
        }
        val vm = modelo { SiloAdminViewModel(SiloRepository(db.siloDao(), servicio)) }
        val abierto = androidx.compose.runtime.mutableStateOf(true)
        mostrar { if (abierto.value) FormularioSilo(vm, 1) { abierto.value = false } }
        texto("Guardar").performClick()
        texto("Ingresa un código.").assertExists()
        texto("Ingresa el tipo de alimento.").assertExists()
        texto("Código del silo").performTextInput("SILO-DEMO")
        texto("Tipo de alimento").performTextInput("Maíz")
        texto("Capacidad total (kg)").performTextInput("1000")
        texto("Nivel actual (kg)").performTextInput("120")
        texto("Guardar").performClick()
        texto("Guardar").assertIsNotEnabled()
        texto("Cancelar").assertIsNotEnabled()
        pendiente.complete(Response.error(400, "interno".toResponseBody()))
        esperar("No se pudo crear el silo (400).")
        texto("SILO-DEMO").assertExists()
        texto("Guardar").performClick()
        ui.waitUntil(10000) { !abierto.value }
        assertEquals(2, servicio.solicitudes)
    }

    @Test fun editarSiloNoPermiteCapacidadInferiorAlNivel() {
        val vm = modelo { SiloAdminViewModel(silos) }
        val silo = Silo(7,1,"SILO-DEMO",1000.0,120.0,EstadoSilo.CRITICO,LocalDateTime.now(),"Maíz")
        mostrar { FormularioSilo(vm, 1, silo) {} }
        texto("Capacidad total (kg)").performTextReplacement("110")
        texto("Guardar cambios").performClick()
        texto("La capacidad no puede ser menor al nivel actual.").assertExists()
        texto("110").assertExists()
    }

    @Test fun reposicionMuestraErroresPorCampo() {
        val vm = modelo { SeguimientoViewModel(seguimiento, silos, granjas) }
        mostrar { SeguimientoScreen(vm, 7, RolUsuario.SUPERVISOR) }
        texto("Reposiciones").performClick()
        val lista = ui.onNode(hasScrollToIndexAction())
        fun pulsar(etiqueta: String) {
            lista.performScrollToNode(hasText(etiqueta))
            texto(etiqueta).performClick()
        }
        pulsar("Programar llegada de alimento")
        pulsar("Guardar programación")
        for (mensaje in listOf("Ingresa una descripción de 1 a 500 caracteres.",
            "Ingresa la cantidad a reponer en kilos, mayor a cero.")) {
            lista.performScrollToNode(hasText(mensaje))
            texto(mensaje).assertIsDisplayed()
        }
    }

    @Test fun registroValidaCampos() {
        val vm = modelo { RegistroViewModel(cuentas) }
        mostrar { RegistroScreen(vm) {} }
        texto("Solicitar cuenta").performScrollTo().performClick()
        ui.onAllNodesWithText("Campo obligatorio").assertCountEquals(4)
    }

    @Test fun recuperacionAdmiteRutHistorico() {
        val vm = modelo { RecuperacionViewModel(cuentas) }
        mostrar { RecuperacionScreen(vm) {} }
        texto("RUT").performScrollTo().performTextInput("12345678-9")
        texto("Solicitar recuperación").performScrollTo().performClick()
        esperar("Código temporal")
        texto("Restablecer contraseña").performScrollTo().performClick()
        ui.onAllNodesWithText("Campo obligatorio").assertCountEquals(3)
    }

    @Test fun perfilMuestraDatosSinEdicionDePrivilegios() {
        val vm = modelo { PerfilViewModel(cuentas) }
        mostrar { PerfilScreen(vm, {}, {}, {}) }
        esperar("OPERARIO")
        texto("ACTIVA").assertExists()
        texto("Guardar nombre").assertExists()
        texto("Cambiar contraseña").assertExists()
        texto("Asignar rol").assertDoesNotExist()
    }

    @Test fun administracionBuscaPendientes() {
        val vm = modelo { UsuarioAdminViewModel(cuentas) }
        mostrar { UsuarioAdminScreen(vm, 90, false) {} }
        esperar("Revisar y aprobar")
        texto("Buscar por nombre o RUT").performTextInput("nadie")
        esperar("No hay resultados para mostrar.")
    }

    @Test fun inicioAdministrativoSinAccesosOperativos() {
        val admin = Usuario(90,"12345678-5","Admin local",RolUsuario.ADMINISTRADOR,1)
        kotlinx.coroutines.runBlocking {
            db.usuarioDao().insertarUsuarios(listOf(admin))
            assertEquals(admin, db.usuarioDao().obtenerUsuarioPorId(admin.id).first())
        }
        mostrar { InicioAdmin(admin, {}, {}, {}, {}, {}) }
        texto("Usuarios").assertExists()
        texto("Recuperaciones").assertExists()
        texto("Mi perfil").assertExists()
        listOf("Silos","Alertas","Movimientos","Guardar PDF","Granjas").forEach {
            texto(it).assertDoesNotExist()
        }
    }

    @Test fun pdfNativoYSelectorDeDocumentos() {
        val silo = Silo(1,1,"Silo prueba",100.0,50.0,EstadoSilo.NORMAL,LocalDateTime.now())
        val salida = java.io.ByteArrayOutputStream()
        GeneradorReportePdf.escribir(salida, "Prueba", ResumenUiState(idGranja = 1, silosDisponibles = listOf(silo)))
        assertEquals("%PDF", salida.toByteArray().take(4).toByteArray().decodeToString())
        val selector = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
        val intent = selector.createIntent(ui.activity, "prueba.pdf")
        assertEquals(android.content.Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertEquals("application/pdf", intent.type)
        assertEquals(null, selector.parseResult(android.app.Activity.RESULT_CANCELED, null))
    }

    @Test fun reportesDesdeResumen() {
        val vm = modelo { ResumenViewModel(silos, movimientos, granjas) }
        mostrar { ResumenScreen(vm, 1) }
        texto("Reportes").performScrollTo().performClick()
        esperar("Guardar PDF")
        ui.waitUntil(15000) { vm.resumen.value.totalSilos > 0 && !vm.cargando.value }
        texto("Guardar PDF").performScrollTo().assertIsEnabled()
        // Solo la ejecución solicitada en el AVD desechable guarda un documento de prueba.
        if (!aislado()) return
        texto("Guardar PDF").performClick()
        val automatizacion = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
        var guardado = false
        ui.waitUntil(20000) {
            val raiz = automatizacion.rootInActiveWindow
            if (raiz?.packageName?.toString()?.endsWith(".documentsui") == true) {
                val boton = listOf("Save", "Guardar").flatMap { raiz.findAccessibilityNodeInfosByText(it) }
                    .firstOrNull { it.isClickable && it.isEnabled && it.text?.toString()?.lowercase() in listOf("save","guardar") }
                guardado = boton?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) == true
            }
            guardado
        }
        // El selector del sistema aún puede tener el foco después de aceptar el archivo.
        ui.waitUntil(20000) { ui.activity.hasWindowFocus() }
        esperar("Reporte PDF guardado correctamente.")
        texto("Abrir último reporte").assertExists()
    }

    private fun aislado() = android.os.Build.HARDWARE == "ranchu" &&
        androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("eftAislado") == "true"

    @Test fun notificacionesRespetanPermisoYCanales() {
        val gestor = GestorNotificaciones(ui.activity)
        gestor.crearCanales()
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            val manager = ui.activity.getSystemService(android.app.NotificationManager::class.java)
            org.junit.Assert.assertNotNull(manager.getNotificationChannel("silos_criticos"))
        }
        val alerta = Alerta(System.nanoTime(),1,EstadoSilo.CRITICO,"Prueba",LocalDateTime.now(),false)
        assertEquals(gestor.estanHabilitadas(), gestor.publicar(alerta,1))
        assertEquals(false, gestor.publicar(alerta.copy(leida = true),1))
        if (aislado()) {
            val programador = com.example.monitoreosilo.notificaciones.ProgramadorAlertas(ui.activity)
            val trabajos = androidx.work.WorkManager.getInstance(ui.activity)
            fun periodico() = trabajos.getWorkInfosForUniqueWork("revision_periodica_alertas")
                .get(10, java.util.concurrent.TimeUnit.SECONDS).any { !it.state.isFinished }
            try {
                programador.programar(123L, 1L)
                ui.waitUntil(10000) { periodico() }
            } finally {
                programador.cancelar()
            }
            ui.waitUntil(10000) { !periodico() }
            if (gestor.estanHabilitadas()) {
                val manager = ui.activity.getSystemService(android.app.NotificationManager::class.java)
                ui.waitUntil(10000) { manager.activeNotifications.any { it.tag?.startsWith("alerta_${alerta.id}_") == true } }
                assertEquals(false, gestor.publicar(alerta,1))
            }
        }
    }

    @Test fun accesoValidaCamposMuestraLaClaveYExplicaUnRechazo() {
        val contexto = object : ContextWrapper(ui.activity.applicationContext) {
            override fun getApplicationContext(): Context = this
            override fun getSharedPreferences(name: String, mode: Int) =
                baseContext.getSharedPreferences("ui_prueba_acceso", mode)
        }
        val vm = modelo { SesionViewModel(db.usuarioDao(), api, contexto) }
        mostrar { LoginScreen(vm) { throw AssertionError("Se aceptó el acceso rechazado") } }
        texto("Ingresar").performScrollTo().performClick()
        texto("Ingresa tu RUT").assertExists()
        texto("Ingresa tu contraseña").assertExists()
        texto("RUT").performScrollTo().performTextInput("12345678-9")
        texto("Contraseña").performScrollTo().performTextInput("solo-demo")
        ui.onNodeWithContentDescription("Mostrar contraseña").performClick()
        ui.onNodeWithContentDescription("Ocultar contraseña").assertExists()
        texto("solo-demo").assertExists()
        texto("Ingresar").performScrollTo().performClick()
        texto("Ingresando…").assertIsNotEnabled()
        api.acceso.complete(Response.error(401, "".toResponseBody()))
        esperar("RUT o contraseña incorrectos")
        texto("Ingresar").assertIsEnabled()
    }

    @Test fun inicioMuestraClimaSimuladoYAccesosSegunRol() {
        // Al conceder notificaciones, Home puede programar trabajo real en ON_RESUME.
        Assume.assumeFalse(GestorNotificaciones(ui.activity).estanHabilitadas())
        modelo { ClimaViewModel(ClimaRepository(object : ClimaApiService {
            override suspend fun obtenerClima(latitud: Double, longitud: Double, datos: String) =
                ClimaDto(ClimaActualDto(18.5, 65, 8.0, 0))
        })) }
        val rol = androidx.compose.runtime.mutableStateOf(RolUsuario.OPERARIO)
        var accion = ""
        mostrar {
            HomeScreen(Usuario(4, "12345678-9", "Ana Demo", rol.value, 1),
                onVerSilos = { accion = "silos" }, onVerAlertas = { accion = "alertas" },
                onVerGranjas = {}, onVerResumen = { accion = "resumen" }, onNuevoMovimiento = { accion = "movimiento" })
        }
        texto("Hola, Ana").performScrollTo().assertIsDisplayed()
        texto("18.5 °C").performScrollTo().assertIsDisplayed()
        texto("Nuevo movimiento").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("movimiento", accion); rol.value = RolUsuario.SUPERVISOR }
        texto("Nuevo movimiento").assertDoesNotExist()
        texto("Revisar alertas").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("alertas", accion); rol.value = RolUsuario.JEFATURA }
        texto("Resumen y reportes").performScrollTo().performClick()
        ui.runOnIdle { assertEquals("resumen", accion) }
    }

    @Test fun listadoSeleccionaSiloYPermiteCancelarSuEliminacion() {
        val vm = modelo { SiloListViewModel(silos) }
        val administracion = androidx.compose.runtime.mutableStateOf(false)
        var seleccionado = 0L
        mostrar {
            SilosScreen(vm, 1, { seleccionado = it }, puedeAdministrarSilos = administracion.value,
                onEliminarSilo = { throw AssertionError("Cancelar no debe eliminar") })
        }
        ui.waitUntil(10_000) { vm.silos.value.any { it.id == 7L } }
        val lista = ui.onNode(hasScrollToIndexAction())
        lista.performScrollToNode(hasText("SILO-DEMO"))
        texto("SILO-DEMO").performClick()
        ui.runOnIdle { assertEquals(7L, seleccionado) }
        texto("Eliminar").assertDoesNotExist()
        ui.runOnIdle { administracion.value = true }
        lista.performScrollToNode(hasText("Eliminar"))
        texto("Eliminar").performClick()
        texto("Eliminar silo").assertIsDisplayed()
        texto("Cancelar").performClick()
        texto("Eliminar silo").assertDoesNotExist()
    }

    @Test fun detallePermiteConsultarElHistorialVacio() {
        val vm = modelo { SiloDetailViewModel(silos, movimientos, granjas) }
        // El detalle exige un silo guardado antes del refresco.
        kotlinx.coroutines.runBlocking { silos.sincronizarSilosPorGranja(1).getOrThrow() }
        mostrar { SiloDetailScreen(vm, 7, {}) }
        esperar("Movimientos")
        texto("Movimientos").performClick()
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("No hay movimientos guardados para este silo."))
        texto("No hay movimientos guardados para este silo.").assertIsDisplayed()
    }

    @Test fun formularioCorrigeCantidadYRevisaUnConsumoSinGuardarlo() {
        val vm = modelo { MovimientoViewModel(movimientos, silos, granjas, seguimiento) }
        var revisiones = 0
        mostrar { RegistrarMovimientoScreen(vm, 7, 4, { revisiones++ }) }
        ui.onNode(hasText("Carga") and hasClickAction()).performScrollTo().performClick()
        texto("Consumo").performClick()
        texto("Revisar movimiento").performScrollTo().performClick()
        texto("Ingresa la cantidad.").assertExists()
        ui.runOnIdle { assertEquals(0, revisiones) }
        texto("Cantidad").performScrollTo().performTextInput("12,5")
        val notas = texto("Observaciones (opcional)")
        notas.performScrollTo().performTextInput("a".repeat(501))
        texto("Revisar movimiento").performScrollTo().performClick()
        texto("Máximo 500 caracteres.").assertExists()
        ui.runOnIdle { assertEquals(0, revisiones) }
        notas.performScrollTo().performTextClearance()
        texto("Revisar movimiento").performScrollTo().performClick()
        ui.runOnIdle { assertEquals(1, revisiones); assertEquals(TipoMovimiento.CONSUMO, vm.formulario.value.tipo) }
    }

    @Test fun alertasDistingueElFiltroDeLeidas() {
        val vm = modelo { AlertaViewModel(AlertaRepository(db.alertaDao(), api), silos, granjas) }
        mostrar { AlertasScreen(vm, 1, {}) }
        texto("Leídas").performClick()
        val vacio = "No hay alertas leídas"
        ui.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(vacio))
        texto(vacio).assertIsDisplayed()
    }

    @Test fun seguimientoDeJefaturaConsultaEntregasSinProgramarlas() {
        val vm = modelo { SeguimientoViewModel(seguimiento, silos, granjas) }
        mostrar { SeguimientoScreen(vm, 7, RolUsuario.JEFATURA) }
        texto("Reposiciones").performClick()
        val lista = ui.onNode(hasScrollToIndexAction())
        lista.performScrollToNode(hasText("Todos (0)"))
        texto("Todos (0)").performClick()
        lista.performScrollToNode(hasText("Todavía no hay reposiciones registradas."))
        texto("Todavía no hay reposiciones registradas.").assertIsDisplayed()
        texto("Programar llegada de alimento").assertDoesNotExist()
    }

    @Test fun vistaPreviaDelResumenSoloCuentaElSiloSeleccionado() {
        val silo = Silo(7, 1, "SILO-DEMO", 1000.0, 120.0, EstadoSilo.CRITICO, LocalDateTime.of(2026, 5, 12, 9, 0), "Maíz")
        val resumen = ResumenUiState(idGranja = 1, idSiloSeleccionado = 7,
            silosDisponibles = listOf(silo, silo.copy(id = 8, codigo = "OTRO", nivelActual = 200.0)))
        mostrar { androidx.compose.foundation.layout.Column {
            VistaPreviaReporte("Granja Demo", resumen, NumberFormat.getIntegerInstance(Locale.US))
        } }
        texto("Granja Demo").assertIsDisplayed()
        texto("1 silo(s) incluidos").assertIsDisplayed()
        texto("120 kg disponibles").assertIsDisplayed()
        texto("OTRO").assertDoesNotExist()
    }
}

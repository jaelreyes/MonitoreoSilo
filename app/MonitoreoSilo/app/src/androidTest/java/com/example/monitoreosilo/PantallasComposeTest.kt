package com.example.monitoreosilo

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

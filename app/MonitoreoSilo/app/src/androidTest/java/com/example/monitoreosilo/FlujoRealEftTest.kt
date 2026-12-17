package com.example.monitoreosilo

import android.app.NotificationManager
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.network.*
import com.example.monitoreosilo.notificaciones.ProgramadorAlertas
import com.example.monitoreosilo.repository.ClimaRepository
import com.example.monitoreosilo.ui.navigation.AppNavigation
import com.example.monitoreosilo.ui.theme.MonitoreoSiloTheme
import kotlinx.coroutines.runBlocking
import org.junit.*
import retrofit2.Response
import java.security.SecureRandom
import java.util.UUID

// Solo para un AVD de ensayo y un backend local conectado a una copia desechable.
// El coordinador de ensayo prepara el rol inicial exclusivamente en la copia.
class FlujoRealEftTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private val inst = InstrumentationRegistry.getInstrumentation()
    private val api = RetrofitClient.apiService
    private val cuentas = RetrofitClient.cuentas
    private val azar = SecureRandom()
    private fun rut(): String {
        val cuerpo = (40000000 + azar.nextInt(50000000)).toString()
        val suma = cuerpo.reversed().mapIndexed { i, c -> c.digitToInt() * (2 + i % 6) }.sum()
        return cuerpo + "-" + "0K987654321"[suma % 11]
    }
    private fun clave() = UUID.randomUUID().toString() + "a4"
    private fun paso(s: String) = inst.sendStatus(2, Bundle().apply { putString("avance", s) })
    private fun <T> Response<T>.ok(): T {
        check(isSuccessful) { "HTTP " + code() }
        return checkNotNull(body())
    }
    private fun ver(s: String) = ui.waitUntil(20000) {
        ui.onAllNodesWithText(s).fetchSemanticsNodes().isNotEmpty()
    }
    private fun ir(s: String) {
        ver(s)
        val nodo = ui.onNodeWithText(s)
        if (nodo.isNotDisplayed()) nodo.performScrollTo()
        nodo.performClick()
        ui.waitForIdle()
    }
    private fun campo(s: String, valor: String) {
        ver(s)
        ui.onNodeWithText(s).performScrollTo().performTextReplacement(valor)
    }
    private fun foto(nombre: String) {
        if (InstrumentationRegistry.getArguments().getString("vistaEft") != "true") return
        ui.waitForIdle()
        val b = ui.onRoot().captureToImage().asAndroidBitmap()
        val mini = Bitmap.createScaledBitmap(b, 370, 370 * b.height / b.width, true)
        ui.activity.cacheDir.resolve("eft-$nombre.png").outputStream().use {
            mini.compress(Bitmap.CompressFormat.PNG,100,it)
        }
    }
    private fun entrar(id: String, pass: String, titulo: String) {
        campo("RUT", id)
        campo("Contraseña", pass)
        ir("Ingresar")
        ver(titulo)
    }
    private fun salir() {
        ui.onNodeWithContentDescription("Cerrar sesión").performClick()
        ver("Ingresar")
    }
    private fun guardarPdf() {
        paso("abrir_resumen")
        ui.onNodeWithText("Resumen").performClick()
        paso("abrir_reportes")
        ir("Reportes")
        ver("Guardar PDF")
        ui.waitUntil(20000) {
            ui.onAllNodes(hasText("Guardar PDF") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        paso("guardar_documento")
        ui.onNodeWithText("Guardar PDF").performScrollTo()
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        var ventana = ""
        val auto = inst.uiAutomation
        val config = auto.serviceInfo
        config.flags = config.flags or android.accessibilityservice.AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        auto.serviceInfo = config
        Thread.sleep(2500)
        ui.waitUntil(45000) {
            val raiz = auto.windows.mapNotNull { it.root }.firstOrNull {
                it.packageName?.toString()?.endsWith(".documentsui") == true
            } ?: auto.rootInActiveWindow
            val actual = raiz?.packageName?.toString().orEmpty()
            if (actual != ventana) { ventana = actual; paso("ventana_" + actual) }
            if (raiz?.packageName?.toString()?.endsWith(".documentsui") != true) false
            else listOf("Save","Guardar").flatMap { raiz.findAccessibilityNodeInfosByText(it) }
                .firstOrNull { it.isClickable && it.isEnabled && it.text?.toString()?.lowercase() in listOf("save","guardar") }
                ?.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK) == true
        }
        // El selector del sistema aún puede tener el foco después de aceptar el archivo.
        ui.waitUntil(20000) { ui.activity.hasWindowFocus() }
        ver("Reporte PDF guardado correctamente.")
    }

    @Test fun recuperacionRepetidaReal() {
        val args = InstrumentationRegistry.getArguments()
        val marca = args.getString("marca").orEmpty()
        Assume.assumeTrue(android.os.Build.HARDWARE == "ranchu" && args.getString("eftCopia") == "6968510"
            && marca.matches(Regex("[a-z]{14}")))
        val admin = rut()
        val operario = generateSequence { rut() }.first { it.endsWith("K") }
        val inicial = clave()
        val claveAdmin = clave()
        val nueva = clave()
        val nombre = "Ensayo $marca"
        fun pedir() {
            ir("¿Olvidaste tu contraseña?")
            campo("RUT", operario.take(8).reversed().chunked(3).joinToString(".").reversed() + "-k")
            ir("Solicitar recuperación")
            ver("Restablecer contraseña")
            ver("Si corresponde, la solicitud quedará disponible para administración.")
            ui.onNodeWithContentDescription("Volver").performClick()
            ver("Ingresar")
        }
        fun emitir(): String {
            entrar(admin, claveAdmin, "Administración")
            ir("Recuperaciones")
            ver("Generar código")
            ui.onNodeWithContentDescription("Actualizar").performClick()
            ui.waitForIdle()
            ver(nombre)
            runBlocking { check(cuentas.pendientes().ok().single().rut == operario) }
            ir("Generar código")
            ir("Confirmar")
            ver("Código de un solo uso")
            val codigo = ui.onAllNodes(SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes().flatMap {
                    it.config[androidx.compose.ui.semantics.SemanticsProperties.Text]
                }.single { it.text.matches(Regex("[a-zA-Z0-9_-]{22}")) }.text
            ir("Cerrar")
            ver("No hay resultados para mostrar.")
            ui.onNodeWithContentDescription("Volver").performClick()
            ir("Cerrar sesión")
            ver("Ingresar")
            return codigo
        }
        try {
            CredencialApi.inicializar(ui.activity)
            CredencialApi.borrar()
            runBlocking {
                check(cuentas.registrar(Registro("Control $marca", admin, claveAdmin)).code() == 202)
                check(cuentas.registrar(Registro(nombre, operario, inicial)).code() == 202)
            }
            paso("fixture")
            Thread.sleep(6500)
            ui.setContent { MonitoreoSiloTheme { AppNavigation() } }
            pedir()
            val primero = emitir()
            paso("primera_emision_OK")
            runBlocking { check(cuentas.confirmar(Confirmacion(operario, "incorrecto", nueva)).code() == 400) }
            pedir()
            val segundo = emitir()
            check(primero != segundo)
            runBlocking { check(cuentas.confirmar(Confirmacion(operario, primero, nueva)).code() == 400) }
            paso("repeticion_listado_reemplazo_OK")
            ir("¿Olvidaste tu contraseña?")
            ir("Ya tengo un código")
            campo("RUT", operario)
            campo("Código temporal", segundo)
            campo("Nueva contraseña", nueva)
            campo("Confirmar contraseña", nueva)
            ir("Restablecer contraseña")
            ver("Contraseña actualizada. Ya puedes iniciar sesión.")
            ir("Volver al inicio de sesión")
            runBlocking {
                check(cuentas.confirmar(Confirmacion(operario, segundo, clave())).code() == 400)
                check(api.login(LoginRequest(operario, inicial)).code() == 401)
            }
            entrar(operario, nueva, "Hola, Ensayo")
            paso("restablecimiento_login_y_reuso_OK")
        } finally {
            CredencialApi.borrar()
        }
    }

    @Test fun recorridoReal() {
        val args = InstrumentationRegistry.getArguments()
        val marca = args.getString("marca").orEmpty()
        Assume.assumeTrue(android.os.Build.HARDWARE == "ranchu" && args.getString("eftCopia") == "6968510"
            && marca.matches(Regex("[a-z]{14}")))
        val admin = rut()
        val operario = rut()
        val supervisor = rut()
        val jefe = rut()
        val inicial = clave()
        val claveAdmin = clave()
        val claveJefe = clave()
        val claveSupervisor = clave()
        val nueva = clave()
        val final = clave()
        try {
            CredencialApi.inicializar(ui.activity)
            CredencialApi.borrar()
            if (args.getString("continuar") == "operaciones") {
                runBlocking {
                    for ((nombre, usuario, pass) in listOf(
                        Triple("Direccion", jefe, claveJefe), Triple("Renovado", operario, final),
                        Triple("Revision", supervisor, claveSupervisor))) {
                        check(cuentas.registrar(Registro("$nombre $marca", usuario, pass)).code() == 202)
                    }
                }
                paso("continuar")
                Thread.sleep(4000)
                ui.setContent { MonitoreoSiloTheme { AppNavigation() } }
                entrar(jefe, claveJefe, "Hola, Direccion")
                val silo = runBlocking {
                    api.obtenerSilos().ok().last { it.codigo.matches(Regex("N-[a-z]{14}")) && it.nivelActual == 550.0 }
                }
                pendientes(silo, operario, final, supervisor, claveSupervisor)
                return
            }
            paso("preparando")
            runBlocking {
                check(cuentas.registrar(Registro("Ensayo " + marca, admin, claveAdmin)).code() == 202)
            }
            paso("fixture")
            Thread.sleep(3500)
            ui.setContent { MonitoreoSiloTheme { AppNavigation() } }
            ver("Registrarse")
            foto("login")
            ir("Registrarse")
            ver("Solicitar cuenta")
            foto("registro")
            campo("Nombre completo","Prueba Operativa")
            campo("RUT",operario)
            campo("Contraseña",inicial)
            campo("Confirmar contraseña",inicial)
            ir("Solicitar cuenta")
            ver("Solicitud recibida. Si corresponde, un administrador deberá aprobarla y asignar tu granja.")
            ir("Volver al inicio de sesión")
            runBlocking { check(api.login(LoginRequest(operario,inicial)).code() == 401) }
            paso("registro_y_bloqueo_OK")
            entrar(admin,claveAdmin,"Administración")
            foto("admin")
            ir("Usuarios")
            ver("Nuevo usuario")
            campo("Buscar por nombre o RUT","Prueba Operativa")
            ver("Revisar y aprobar")
            val granja = runBlocking { cuentas.granjas().ok().first() }
            val id = runBlocking { cuentas.usuarios().ok().single { it.rut == operario }.id }
            paso("admin_lista_OK")
            runBlocking {
                check(api.obtenerSilos().code() == 403)
                check(api.obtenerAlertas().code() == 403)
                check(api.obtenerGranjas().code() == 403)
                check(cuentas.estado(cuentas.perfil().ok().id,Activacion(false)).code() == 409)
                cuentas.editar(id, Edicion("Prueba Operativa",RolUsuario.OPERARIO,granja.id)).ok()
                cuentas.estado(id,Activacion(true)).ok()
                cuentas.crear(Alta("Revision Campo",supervisor,claveSupervisor,RolUsuario.SUPERVISOR,granja.id)).ok()
                cuentas.crear(Alta("Direccion Local",jefe,claveJefe,RolUsuario.JEFATURA,granja.id)).ok()
                cuentas.estado(id,Activacion(false)).ok()
                check(api.login(LoginRequest(operario,inicial)).code()==401)
                cuentas.estado(id,Activacion(true)).ok()
            }
            paso("aprobacion_granja_roles_desactivacion_OK")
            ui.onNodeWithContentDescription("Volver").performClick()
            ir("Cerrar sesión")
            entrar(operario,inicial,"Hola, Prueba")
            ui.onNodeWithContentDescription("Abrir menú").performClick()
            ir("Mi perfil")
            ver("Guardar nombre")
            campo("Nombre completo","Renovado Local")
            ir("Guardar nombre")
            ver("Nombre actualizado")
            runBlocking { check(cuentas.perfil().ok().nombre == "Renovado Local") }
            campo("Contraseña actual",inicial)
            campo("Nueva contraseña",nueva)
            campo("Confirmar contraseña",nueva)
            ir("Cambiar contraseña")
            ir("Confirmar")
            ver("Contraseña actualizada. Inicia sesión nuevamente.")
            check(CredencialApi.token()==null)
            runBlocking { check(api.login(LoginRequest(operario,inicial)).code()==401) }
            paso("perfil_y_cierre_OK")
            ir("¿Olvidaste tu contraseña?")
            ver("Solicitar recuperación")
            foto("recuperacion")
            campo("RUT",operario)
            ir("Solicitar recuperación")
            ver("Restablecer contraseña")
            ir("Volver al inicio de sesión")
            entrar(admin,claveAdmin,"Administración")
            ir("Recuperaciones")
            ver("Generar código")
            val temporal = runBlocking { cuentas.emitir(id,Verificacion(true)).ok() }
            ui.onNodeWithContentDescription("Volver").performClick()
            ir("Cerrar sesión")
            ir("¿Olvidaste tu contraseña?")
            ir("Ya tengo un código")
            campo("RUT",operario)
            campo("Código temporal",temporal.codigo)
            campo("Nueva contraseña",final)
            campo("Confirmar contraseña",final)
            ir("Restablecer contraseña")
            ver("Contraseña actualizada. Ya puedes iniciar sesión.")
            ir("Volver al inicio de sesión")
            runBlocking {
                check(cuentas.confirmar(Confirmacion(operario,temporal.codigo,clave())).code()==400)
                check(api.login(LoginRequest(operario,nueva)).code()==401)
            }
            paso("recuperacion_y_reuso_OK")
            entrar(jefe,claveJefe,"Hola, Direccion")
            val datos = NuevoSiloRequest(granja.id,"EFT-"+marca,"Maíz",1000.0,550.0)
            val silo = runBlocking {
                check(cuentas.usuarios().code()==403)
                val creado = api.crearSilo(datos).ok()
                check(api.obtenerSilos().ok().any { it.id == creado.id })
                check(api.actualizarSilo(creado.id,ActualizarSiloRequest(datos.codigo,"Avena",1100.0)).ok().tipoAlimento=="Avena")
                check(api.eliminarSilo(creado.id).code()==204)
                check(api.obtenerSilos().ok().none { it.id==creado.id })
                api.crearSilo(datos.copy(codigo = "N-"+marca)).ok()
            }
            paso("jefatura_CRUD_OK")
            pendientes(silo, operario, final, supervisor, claveSupervisor)
        } catch (e: Throwable) {
            val linea = e.stackTrace.filter { it.fileName=="FlujoRealEftTest.kt" }.joinToString { it.lineNumber.toString() }
            throw AssertionError("Fallo en línea $linea de tipo ${e.javaClass.simpleName}")
        } finally {
            CredencialApi.borrar()
        }
    }

    private fun pendientes(silo: SiloDto, operario: String, final: String, supervisor: String, claveSupervisor: String) {
            val datos = NuevoSiloRequest(silo.idGranja, silo.codigo, "Maíz", 1000.0, 550.0)
            val pdf = runCatching { guardarPdf() }
            if (pdf.isSuccess) paso("pdf_OK")
            else {
                paso("pdf_pendiente")
                inst.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
                ui.waitForIdle()
            }
            salir()
            entrar(operario,final,"Hola, Renovado")
            val incidencia = runBlocking {
                api.crearSeguimiento(NuevoSeguimientoRequest(silo.id,"INCIDENCIA","Revisar compuerta")).ok()
            }
            val alerta = runBlocking {
                check(api.crearSilo(datos).code()==403 && cuentas.usuarios().code()==403)
                val id = cuentas.perfil().ok().id
                check(api.obtenerGranjas().ok().all { it.id == silo.idGranja })
                val mov = api.registrarMovimiento(NuevoMovimientoRequest(silo.id,"CONSUMO",450.0,id)).ok()
                check(mov.nivelPosterior==100.0)
                check(api.obtenerMovimientosPorSilo(silo.id).ok().any { it.id==mov.id })
                api.obtenerAlertas().ok().first { it.idSilo==silo.id && it.tipo=="CRITICO" }
            }
            paso("movimiento_alerta_OK")
            ProgramadorAlertas(ui.activity).revisarAhora()
            val manager = ui.activity.getSystemService(NotificationManager::class.java)
            ui.waitUntil(60000) { manager.activeNotifications.any { it.tag?.startsWith("alerta_${alerta.id}_")==true } }
            paso("notificacion_OK")
            salir()
            entrar(supervisor,claveSupervisor,"Hola, Revision")
            runBlocking {
                check(cuentas.usuarios().code()==403 && api.crearSilo(datos).code()==403)
                check(api.obtenerGranjas().ok().size>=3)
                check(api.marcarAlertaLeida(alerta.id).ok().leida)
                check(api.obtenerAlertas().ok().any { it.id == alerta.id && it.leida })
            }
            runBlocking {
                check(api.cerrarSeguimiento(incidencia.id,CerrarSeguimientoRequest("Revisada")).ok().estado == "RESUELTA")
                val entrega = api.crearSeguimiento(NuevoSeguimientoRequest(silo.id,"REPOSICION","Entrega",
                    java.time.LocalDateTime.now().plusDays(2).withNano(0).toString(),100.0)).ok()
                check(entrega.estado == "PROGRAMADA")
                check(api.cerrarSeguimiento(entrega.id,CerrarSeguimientoRequest("Cancelada")).ok().estado == "CANCELADA")
                check(api.obtenerSeguimientos(silo.id).ok().any { it.id == incidencia.id && it.estado == "RESUELTA" })
            }
            paso("seguimientos_OK")
            paso("supervisor_lectura_OK")
            salir()
            pdf.getOrThrow()
            paso("fin_OK")
    }

    @Test fun climaReal() {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("eftCopia") == "6968510")
        runBlocking {
            val actual = ClimaRepository().obtenerClima(-33.69,-71.21).current
            check(actual.temperature_2m.isFinite() && actual.relative_humidity_2m in 0..100)
        }
        paso("OpenMeteo_OK")
    }
}

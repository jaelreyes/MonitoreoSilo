package com.example.monitoreosilo

import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.network.*
import com.example.monitoreosilo.repository.CuentaRepository
import com.example.monitoreosilo.ui.viewmodel.*
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CuentasTest : StringSpec({
    lateinit var api: CuentaApi
    lateinit var repo: CuentaRepository
    lateinit var main: TestDispatcher
    val clave = java.util.UUID.randomUUID().toString() + "a1"
    val datos = mapOf(NOMBRE to "Ana Díaz", RUT to "12.345.678-5", CLAVE to clave, REPETIR to clave)
    val p = PerfilDto(7,"12345678-5","Ana Díaz",RolUsuario.OPERARIO,2,EstadoCuenta.ACTIVA)
    val pendiente = p.copy(idGranja = null, estado = EstadoCuenta.PENDIENTE)
    fun <T> fallo(n: Int) = Response.error<T>(n, "".toResponseBody())
    beforeTest {
        main = StandardTestDispatcher()
        Dispatchers.setMain(main)
        api = mockk()
        repo = CuentaRepository(api)
        coEvery { api.usuarios() } returns Response.success(listOf(pendiente))
        coEvery { api.granjas() } returns Response.success(listOf(GranjaAsignable(2,"Central")))
        coEvery { api.pendientes() } returns Response.success(listOf(p))
    }
    afterTest { Dispatchers.resetMain() }

    "Las rutas públicas no propagan una sesión ni la invalidan por un 401" {
        listOf("login", "registro", "recuperacion/solicitar", "recuperacion/confirmar").forEach {
            RetrofitClient.esPublica("/api/auth/$it") shouldBe true
        }
        listOf("auth/logout", "usuarios/me", "admin/usuarios", "alertas").forEach {
            RetrofitClient.esPublica("/api/$it") shouldBe false
        }
    }
    "Administrador queda fuera de las operaciones y de la revisión de alertas" {
        RolUsuario.entries.forEach {
            it.operativo shouldBe (it != RolUsuario.ADMINISTRADOR)
            it.revisaAlertas shouldBe (it in listOf(RolUsuario.OPERARIO, RolUsuario.SUPERVISOR))
        }
    }
    "Registro valida datos obligatorios, dígito, nombre y contraseñas" {
        val vm = RegistroViewModel(repo)
        vm.registrar(emptyMap())
        vm.respuesta.value.errores.size shouldBe 4
        listOf(RUT to "12345678-9", RUT to "123", RUT to "00000000-0",
            NOMBRE to "9", CLAVE to "corta", CLAVE to "abcdefgh", CLAVE to "á".repeat(36)+"1",
            REPETIR to "otra").forEach { (c,v) ->
            vm.registrar(datos + (c to v))
            vm.respuesta.value.errores.containsKey(c) shouldBe true
            vm.corregir(c)
            vm.respuesta.value.errores.containsKey(c) shouldBe false
        }
        coVerify(exactly = 0) { api.registrar(any()) }
    }
    "Registro normaliza RUT, procesa 202 sin cuerpo y bloquea duplicados" {
        runTest(main) {
            coEvery { api.registrar(any()) } returns Response.success<Unit>(202,null)
            val vm = RegistroViewModel(repo)
            repeat(2) { vm.registrar(datos) }
            vm.respuesta.value.cargando shouldBe true
            runCurrent()
            vm.respuesta.value.cargando shouldBe false
            (vm.respuesta.value.mensaje != null) shouldBe true
            vm.registrar(datos)
            coVerify(exactly = 1) { api.registrar(match { it.rut == p.rut }) }
        }
    }
    "Registro informa errores HTTP y de red y permite reintentar" {
        runTest(main) {
            val vm = RegistroViewModel(repo)
            for (n in listOf(400,401,403,409,500)) {
                coEvery { api.registrar(any()) } returns fallo(n)
                vm.registrar(datos)
                runCurrent()
                (vm.respuesta.value.error != null) shouldBe true
            }
            coEvery { api.registrar(any()) } throws IOException()
            vm.registrar(datos)
            runCurrent()
            vm.respuesta.value.error!!.contains("conexión") shouldBe true
        }
    }
    "Recuperación acepta formato histórico y maneja un código inválido antes del 204" {
        runTest(main) {
            val vm = RecuperacionViewModel(repo)
            val d = datos + mapOf(RUT to "12345678-9", NUEVA to clave, CODIGO to "simulado")
            coEvery { api.solicitar(any()) } returns Response.success<Unit>(202,null)
            vm.enviar(d)
            runCurrent()
            vm.paso.value shouldBe RecuperacionViewModel.Paso.CONFIRMAR
            coEvery { api.confirmar(any()) } returns fallo(400)
            vm.enviar(d)
            runCurrent()
            vm.respuesta.value.error!!.contains("vencido") shouldBe true
            coEvery { api.confirmar(any()) } returns Response.success<Unit>(204,null)
            vm.enviar(d)
            runCurrent()
            vm.paso.value shouldBe RecuperacionViewModel.Paso.LISTO
            vm.enviar(d)
            coVerify(exactly = 2) { api.confirmar(any()) }
        }
    }
    "Recuperación sin conexión permanece en el paso inicial" {
        runTest(main) {
            val vm = RecuperacionViewModel(repo)
            coEvery { api.solicitar(any()) } throws IOException()
            vm.enviar(datos)
            runCurrent()
            vm.paso.value shouldBe RecuperacionViewModel.Paso.SOLICITAR
            vm.cambiarPaso(true)
            vm.enviar(datos)
            vm.respuesta.value.errores.containsKey(CODIGO) shouldBe true
            vm.cambiarPaso(false)
            vm.respuesta.value.errores.isEmpty() shouldBe true
        }
    }
    "Perfil publica el nombre y sale solo al confirmar la nueva clave" {
        runTest(main) {
            val vm = PerfilViewModel(repo)
            var local: PerfilDto? = null
            coEvery { api.perfil() } returns Response.success(p)
            vm.cargar { local = it }
            runCurrent()
            local shouldBe p
            coEvery { api.modificar(any()) } returns Response.success(p.copy(nombre = "Luz"))
            vm.guardar(mapOf(NOMBRE to "Luz")) { local = it }
            runCurrent()
            vm.perfil.value?.nombre shouldBe "Luz"
            local shouldBe vm.perfil.value
            var salida = false
            val d = datos + mapOf(ACTUAL to clave, NUEVA to clave)
            vm.cambiar(d) { salida = true }
            vm.respuesta.value.errores.containsKey(NUEVA) shouldBe true
            coEvery { api.cambiar(any()) } returns fallo(400)
            vm.cambiar(d + (ACTUAL to "previa")) { salida = true }
            runCurrent()
            salida shouldBe false
            coEvery { api.cambiar(any()) } returns Response.success<Unit>(204,null)
            vm.cambiar(d + (ACTUAL to "previa")) { salida = true }
            runCurrent()
            salida shouldBe true
        }
    }
    "Administrador filtra, asigna granja, aprueba y desactiva sin modificar su cuenta" {
        runTest(main) {
            val vm = UsuarioAdminViewModel(repo)
            vm.cargar()
            runCurrent()
            vm.lista.value.filtrar("ANA",EstadoCuenta.PENDIENTE,false) shouldBe listOf(pendiente)
            vm.lista.value.filtrar("12.345",null,true) shouldBe listOf(pendiente)
            vm.lista.value.filtrar("",EstadoCuenta.ACTIVA,false).size shouldBe 0
            vm.guardar(7,p,datos,p.rol,2,false) {}
            (vm.respuesta.value.error != null) shouldBe true
            vm.guardar(1,pendiente,datos,p.rol,null,true) {}
            (vm.respuesta.value.error != null) shouldBe true
            vm.cambiarEstado(1,pendiente)
            vm.cambiarEstado(7,p)
            coVerify(exactly = 0) { api.estado(any(),any()) }
            coEvery { api.editar(7,any()) } returns Response.success(pendiente.copy(idGranja = 2))
            coEvery { api.estado(7,match { it.activa }) } returns Response.success(p)
            vm.guardar(1,pendiente,datos,p.rol,2,true) {}
            runCurrent()
            vm.lista.value.usuarios.single() shouldBe p
            coEvery { api.estado(7,match { !it.activa }) } returns Response.success(p.copy(estado = EstadoCuenta.DESACTIVADA))
            vm.cambiarEstado(1,p)
            runCurrent()
            vm.lista.value.usuarios.single().estado shouldBe EstadoCuenta.DESACTIVADA
        }
    }
    "Alta administrativa y emisión de código solamente para otra cuenta solicitante" {
        runTest(main) {
            val vm = UsuarioAdminViewModel(repo)
            vm.cargar()
            runCurrent()
            var mostrado = false
            vm.emitir(7,7) { mostrado = true }
            vm.emitir(1,9) { mostrado = true }
            mostrado shouldBe false
            coEvery { api.emitir(7,any()) } returns Response.success(CodigoTemporal("simulado","2030-01-01T00:00:00Z"))
            vm.emitir(1,7) { mostrado = true }
            runCurrent()
            mostrado shouldBe true
            vm.lista.value.solicitudes.isEmpty() shouldBe true
            coEvery { api.crear(any()) } returns Response.success(p.copy(id=8))
            vm.guardar(1,null,datos,p.rol,2,false) {}
            runCurrent()
            vm.lista.value.usuarios.size shouldBe 2
        }
    }
    "El repositorio respeta cancelaciones y detecta respuestas incompletas" {
        runTest(main) {
            coEvery { api.perfil() } returns Response.success(null)
            repo.perfil().isFailure shouldBe true
            coEvery { api.perfil() } throws CancellationException()
            io.kotest.assertions.throwables.shouldThrow<CancellationException> { repo.perfil() }
        }
    }
})

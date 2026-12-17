
package com.example.monitoreosilo

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.CredencialApi
import com.example.monitoreosilo.network.LoginRequest
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.network.UsuarioDto
import com.example.monitoreosilo.ui.viewmodel.SesionViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SesionViewModelTest : StringSpec({

    lateinit var usuarioDao: UsuarioDao
    lateinit var apiService: SiloApiService
    lateinit var context: Context
    lateinit var preferencias: SharedPreferences
    lateinit var dispatcher: TestDispatcher
    lateinit var vencida: MutableStateFlow<Boolean>

    var viewModel: SesionViewModel? = null

    val rutValido = "12345678-9"
    val passwordValida = "clavePrueba"
    val tokenPrueba = "token-simulado"

    val usuario = Usuario(
        id = 1L,
        rut = rutValido,
        nombre = "Usuario de prueba",
        rol = RolUsuario.OPERARIO,
        idGranja = 1L
    )

    val dto = UsuarioDto(
        id = 1L,
        rut = rutValido,
        nombre = "Usuario de prueba",
        rol = "OPERARIO",
        idGranja = 1L,
        token = tokenPrueba
    )

    fun crearViewModel(): SesionViewModel {
        return SesionViewModel(
            usuarioDao,
            apiService,
            context
        ).also {
            viewModel = it
        }
    }

    fun probarSesion(caso: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            caso()
        } finally {
            val scope = viewModel?.viewModelScope
            scope?.cancel()
            runCurrent()
            scope?.let { it.coroutineContext.job.isCompleted shouldBe true }
        }
    }

    beforeTest {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)

        usuarioDao = mockk()
        apiService = mockk()
        context = mockk()
        preferencias = mockk()
        vencida = MutableStateFlow(false)
        viewModel = null

        every {
            context.applicationContext
        } returns context

        every {
            context.getSharedPreferences(
                "sesion_usuario",
                Context.MODE_PRIVATE
            )
        } returns preferencias

        every {
            preferencias.getLong("id_usuario", -1L)
        } returns -1L

        mockkObject(CredencialApi)

        every {
            CredencialApi.inicializar(any())
        } just Runs

        every {
            CredencialApi.sesionVencida
        } returns vencida

        every {
            CredencialApi.comprobarVigencia()
        } returns true

        every {
            CredencialApi.token()
        } returns null

        every {
            CredencialApi.guardar(any(), any(), any())
        } returns true

        every {
            CredencialApi.borrar()
        } answers {
            vencida.value = false
        }

        coEvery {
            usuarioDao.insertarUsuarios(any())
        } just Runs

        coEvery {
            apiService.login(any())
        } returns Response.success(dto)

        coEvery {
            apiService.logout(any())
        } returns Response.success(Unit)
    }

    afterTest {
        unmockkObject(CredencialApi)
        Dispatchers.resetMain()
    }

    // ==========================================
    // ESTADOS INICIALES Y RESTAURACION
    // ==========================================

    "Administrador restaurado actualiza Room y cierra tras cambio de contraseña" {
        probarSesion {
            val admin = usuario.copy(rol = RolUsuario.ADMINISTRADOR)
            every { preferencias.getLong("id_usuario", -1L) } returns admin.id
            every { usuarioDao.obtenerUsuarioPorId(admin.id) } returns flowOf(admin)
            val vm = crearViewModel()
            runCurrent()
            vm.usuarioActual.value shouldBe admin
            val perfil = com.example.monitoreosilo.network.PerfilDto(admin.id, admin.rut, "Ana Díaz",
                admin.rol, admin.idGranja, com.example.monitoreosilo.network.EstadoCuenta.ACTIVA)
            vm.actualizarPerfil(perfil)
            vm.usuarioActual.value?.nombre shouldBe perfil.nombre
            coVerify { usuarioDao.insertarUsuarios(listOf(admin.copy(nombre = perfil.nombre))) }
            vm.claveModificada()
            vm.usuarioActual.value shouldBe null
            verify { CredencialApi.borrar() }
        }
    }

    "Login del cuarto rol no conserva privilegios obsoletos" {
        probarSesion {
            coEvery { apiService.login(any()) } returns Response.success(dto.copy(rol = "ADMINISTRADOR"))
            val vm = crearViewModel()
            runCurrent()
            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()
            vm.usuarioActual.value?.rol shouldBe RolUsuario.ADMINISTRADOR
            vm.actualizarPerfil(com.example.monitoreosilo.network.PerfilDto(usuario.id, usuario.rut,
                usuario.nombre, RolUsuario.OPERARIO, usuario.idGranja,
                com.example.monitoreosilo.network.EstadoCuenta.ACTIVA))
            vm.usuarioActual.value shouldBe null
        }
    }

    "01 - Estado inicial correcto" {
        probarSesion {
            val vm = crearViewModel()

            vm.usuarioActual.value shouldBe null
            vm.restaurandoSesion.value shouldBe true
            vm.cargando.value shouldBe false
            vm.errorLogin.value shouldBe null
            vm.errorRut.value shouldBe null
            vm.errorPassword.value shouldBe null
            vm.sesionVencida.value shouldBe false

            runCurrent()

            vm.restaurandoSesion.value shouldBe false
        }
    }

    "02 - Inicializa el administrador de credenciales" {
        probarSesion {
            crearViewModel()
            runCurrent()

            verify(exactly = 1) {
                CredencialApi.inicializar(context)
            }
        }
    }

    "03 - Sin sesion guardada no consulta Room" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.usuarioActual.value shouldBe null

            verify(exactly = 0) {
                usuarioDao.obtenerUsuarioPorId(any())
            }
        }
    }

    "04 - Restaura un usuario con sesion vigente" {
        probarSesion {
            every {
                preferencias.getLong("id_usuario", -1L)
            } returns 1L

            every {
                usuarioDao.obtenerUsuarioPorId(1L)
            } returns flowOf(usuario)

            val vm = crearViewModel()
            runCurrent()

            vm.usuarioActual.value shouldBe usuario
            vm.restaurandoSesion.value shouldBe false
            vm.errorLogin.value shouldBe null
        }
    }

    "05 - No restaura una sesion vencida" {
        probarSesion {
            every {
                preferencias.getLong("id_usuario", -1L)
            } returns 1L

            every {
                CredencialApi.comprobarVigencia()
            } returns false

            val vm = crearViewModel()
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.restaurandoSesion.value shouldBe false

            vm.errorLogin.value shouldBe
                    "Tu sesión venció. Inicia sesión nuevamente."

            verify {
                CredencialApi.borrar()
            }

            verify(exactly = 0) {
                usuarioDao.obtenerUsuarioPorId(any())
            }
        }
    }

    "06 - Elimina credenciales si el usuario no existe en Room" {
        probarSesion {
            every {
                preferencias.getLong("id_usuario", -1L)
            } returns 1L

            every {
                usuarioDao.obtenerUsuarioPorId(1L)
            } returns flowOf(null)

            val vm = crearViewModel()
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.restaurandoSesion.value shouldBe false

            verify {
                CredencialApi.borrar()
            }
        }
    }

    "07 - Maneja errores al recuperar la sesion" {
        probarSesion {
            every {
                preferencias.getLong("id_usuario", -1L)
            } throws IllegalStateException("Error local")

            val vm = crearViewModel()
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo recuperar la sesión. Inicia sesión nuevamente."

            vm.restaurandoSesion.value shouldBe false
            vm.usuarioActual.value shouldBe null
        }
    }

    "08 - No permite login durante la restauracion" {
        probarSesion {
            val vm = crearViewModel()

            vm.iniciarSesion(rutValido, passwordValida)

            runCurrent()

            coVerify(exactly = 0) {
                apiService.login(any())
            }
        }
    }

    // ==========================================
    // VALIDACIONES
    // ==========================================

    "09 - Rechaza RUT vacio" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", passwordValida)

            vm.errorRut.value shouldBe "Ingresa tu RUT"
            vm.errorLogin.value shouldBe "Revisa los campos indicados"

            coVerify(exactly = 0) {
                apiService.login(any())
            }
        }
    }

    "10 - Rechaza RUT compuesto por espacios" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("   ", passwordValida)

            vm.errorRut.value shouldBe "Ingresa tu RUT"
        }
    }

    "11 - Rechaza RUT con formato incorrecto" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("123", passwordValida)

            vm.errorRut.value shouldBe
                    "Usa el formato 12345678-9"

            coVerify(exactly = 0) {
                apiService.login(any())
            }
        }
    }

    "12 - Rechaza RUT sin guion" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("123456789", passwordValida)

            vm.errorRut.value shouldBe
                    "Usa el formato 12345678-9"
        }
    }

    "13 - Rechaza password vacia" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, "")

            vm.errorPassword.value shouldBe
                    "Ingresa tu contraseña"

            vm.errorRut.value shouldBe null
            vm.errorLogin.value shouldBe "Revisa los campos indicados"

            coVerify(exactly = 0) {
                apiService.login(any())
            }
        }
    }

    "14 - Rechaza password compuesta por espacios" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, "   ")

            vm.errorPassword.value shouldBe
                    "Ingresa tu contraseña"
        }
    }

    "15 - Valida ambos campos vacios" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")

            vm.errorRut.value shouldBe "Ingresa tu RUT"

            vm.errorPassword.value shouldBe
                    "Ingresa tu contraseña"

            vm.errorLogin.value shouldBe "Revisa los campos indicados"
            vm.cargando.value shouldBe false
        }
    }

    "16 - Normaliza puntos espacios y letra k del RUT" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("  12.345.678-k  ", passwordValida)
            runCurrent()

            coVerify(exactly = 1) {
                apiService.login(
                    LoginRequest("12345678-K", passwordValida)
                )
            }
        }
    }

    "17 - Acepta formato de RUT con siete digitos" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("1234567-8", passwordValida)
            runCurrent()

            coVerify(exactly = 1) {
                apiService.login(
                    LoginRequest("1234567-8", passwordValida)
                )
            }
        }
    }

    "18 - Conserva la password ingresada sin modificarla" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, " clave ")
            runCurrent()

            coVerify(exactly = 1) {
                apiService.login(
                    LoginRequest(rutValido, " clave ")
                )
            }
        }
    }

    // ==========================================
    // LOGIN EXITOSO
    // ==========================================

    "19 - Inicia sesion correctamente" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe usuario
            vm.cargando.value shouldBe false
            vm.errorLogin.value shouldBe null
        }
    }

    "20 - Guarda el usuario autenticado en Room" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(listOf(usuario))
            }
        }
    }

    "21 - Guarda la credencial del usuario autenticado" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            verify(exactly = 1) {
                CredencialApi.guardar(
                    1L,
                    tokenPrueba,
                    any()
                )
            }
        }
    }

    "22 - Convierte correctamente el rol OPERARIO" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value?.rol shouldBe
                    RolUsuario.OPERARIO
        }
    }

    "23 - Convierte correctamente el rol SUPERVISOR" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(rol = "SUPERVISOR")
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value?.rol shouldBe
                    RolUsuario.SUPERVISOR
        }
    }

    "24 - Convierte correctamente el rol JEFATURA" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(rol = "JEFATURA")
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value?.rol shouldBe
                    RolUsuario.JEFATURA
        }
    }

    // ==========================================
    // ERRORES HTTP Y RESPUESTAS INVALIDAS
    // ==========================================

    "25 - Maneja credenciales incorrectas HTTP 401" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.error(
                401,
                "".toResponseBody()
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "RUT o contraseña incorrectos"

            vm.usuarioActual.value shouldBe null
            vm.cargando.value shouldBe false

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "26 - Maneja error HTTP 500" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo iniciar sesión (500)"

            vm.cargando.value shouldBe false
        }
    }

    "27 - Maneja respuesta exitosa sin cuerpo" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success<UsuarioDto>(null)

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            vm.usuarioActual.value shouldBe null
        }
    }

    "28 - Rechaza token nulo" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(token = null)
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            verify(exactly = 0) {
                CredencialApi.guardar(any(), any(), any())
            }
        }
    }

    "29 - Rechaza token vacio" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(token = "")
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            vm.usuarioActual.value shouldBe null
        }
    }

    "30 - Rechaza token compuesto por espacios" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(token = "   ")
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            vm.usuarioActual.value shouldBe null
        }
    }

    "31 - Rechaza un rol desconocido y revoca el token" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(rol = "DESCONOCIDO")
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    "32 - Rechaza identificador de usuario invalido" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } returns Response.success(
                dto.copy(id = 0L)
            )

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    // ==========================================
    // EXCEPCIONES Y ALMACENAMIENTO
    // ==========================================

    "33 - Maneja error de conexion" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } throws IOException("Sin conexion")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo contactar al servidor. Revisa tu conexión."

            vm.cargando.value shouldBe false
            vm.usuarioActual.value shouldBe null
        }
    }

    "34 - Maneja excepcion inesperada durante login" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } throws IllegalStateException("Error inesperado")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            vm.cargando.value shouldBe false
        }
    }

    "35 - Maneja error al guardar usuario en Room" {
        probarSesion {
            coEvery {
                usuarioDao.insertarUsuarios(any())
            } throws IllegalStateException("Error Room")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    "36 - Maneja almacenamiento fallido de credencial" {
        probarSesion {
            every {
                CredencialApi.guardar(any(), any(), any())
            } returns false

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    "37 - Maneja excepcion al guardar credencial" {
        probarSesion {
            every {
                CredencialApi.guardar(any(), any(), any())
            } throws IllegalStateException("Error de cifrado")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    "38 - Tolera error al revocar una credencial no guardada" {
        probarSesion {
            every {
                CredencialApi.guardar(any(), any(), any())
            } returns false

            coEvery {
                apiService.logout(any())
            } throws IOException("Sin conexion")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.cargando.value shouldBe false

            vm.errorLogin.value shouldBe
                    "No se pudo completar el inicio de sesión."
        }
    }

    // ==========================================
    // CARGA Y CANCELACION
    // ==========================================

    "39 - Mantiene estado cargando durante login" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } coAnswers {
                delay(500)
                Response.success(dto)
            }

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cargando.value shouldBe true

            advanceTimeBy(500)
            runCurrent()

            vm.cargando.value shouldBe false
            vm.usuarioActual.value shouldBe usuario
        }
    }

    "40 - Evita inicios de sesion simultaneos" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } coAnswers {
                delay(500)
                Response.success(dto)
            }

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            vm.iniciarSesion(rutValido, passwordValida)

            runCurrent()
            advanceTimeBy(500)
            runCurrent()

            coVerify(exactly = 1) {
                apiService.login(any())
            }
        }
    }

    "41 - Cancelacion de login no genera error generico" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } throws CancellationException("Cancelado")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cargando.value shouldBe false
            vm.errorLogin.value shouldBe null
            vm.usuarioActual.value shouldBe null
        }
    }

    "42 - Cerrar sesion cancela login en curso" {
        probarSesion {
            coEvery {
                apiService.login(any())
            } coAnswers {
                delay(500)
                Response.success(dto)
            }

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cerrarSesion()

            advanceTimeBy(500)
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.cargando.value shouldBe false

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "43 - Revoca token si se cancela durante guardado en Room" {
        probarSesion {
            coEvery {
                usuarioDao.insertarUsuarios(any())
            } coAnswers {
                delay(500)
            }

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.cargando.value shouldBe false

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }

            verify(exactly = 0) {
                CredencialApi.guardar(any(), any(), any())
            }
        }
    }

    // ==========================================
    // LIMPIEZA DE ERRORES
    // ==========================================

    "44 - Limpia error del RUT" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")
            vm.limpiarErrorRut()

            vm.errorRut.value shouldBe null
            vm.errorLogin.value shouldBe null

            vm.errorPassword.value shouldBe
                    "Ingresa tu contraseña"
        }
    }

    "45 - Limpia error de password" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")
            vm.limpiarErrorPassword()

            vm.errorPassword.value shouldBe null
            vm.errorLogin.value shouldBe null
            vm.errorRut.value shouldBe "Ingresa tu RUT"
        }
    }

    "46 - Limpia todos los errores" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")
            vm.limpiarErrores()

            vm.errorRut.value shouldBe null
            vm.errorPassword.value shouldBe null
            vm.errorLogin.value shouldBe null
        }
    }

    "47 - Nuevo login limpia errores anteriores" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")
            vm.iniciarSesion(rutValido, passwordValida)

            runCurrent()

            vm.errorRut.value shouldBe null
            vm.errorPassword.value shouldBe null
            vm.errorLogin.value shouldBe null
            vm.usuarioActual.value shouldBe usuario
        }
    }

    // ==========================================
    // CIERRE DE SESION
    // ==========================================

    "48 - Cierra sesion y elimina usuario actual" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.cargando.value shouldBe false

            verify {
                CredencialApi.borrar()
            }
        }
    }

    "49 - Solicita cierre remoto con token Bearer" {
        probarSesion {
            every {
                CredencialApi.token()
            } returns tokenPrueba

            val vm = crearViewModel()
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            coVerify(exactly = 1) {
                apiService.logout("Bearer $tokenPrueba")
            }
        }
    }

    "50 - Sin token no solicita cierre remoto" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            coVerify(exactly = 0) {
                apiService.logout(any())
            }

            verify {
                CredencialApi.borrar()
            }
        }
    }

    "51 - Completa cierre local aunque falle la conexion" {
        probarSesion {
            every {
                CredencialApi.token()
            } returns tokenPrueba

            coEvery {
                apiService.logout(any())
            } throws IOException("Sin conexion")

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            vm.usuarioActual.value shouldBe null
            vm.errorLogin.value shouldBe null
            vm.cargando.value shouldBe false
        }
    }

    "52 - Cerrar sesion limpia errores de validacion" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion("", "")
            vm.cerrarSesion()

            vm.errorRut.value shouldBe null
            vm.errorPassword.value shouldBe null
            vm.errorLogin.value shouldBe null
        }
    }

    // ==========================================
    // VENCIMIENTO DE SESION
    // ==========================================

    "53 - Cierra automaticamente una sesion vencida" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            vencida.value = true
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "Tu sesión venció. Inicia sesión nuevamente."

            verify {
                CredencialApi.borrar()
            }
        }
    }

    "54 - Comprueba vigencia cada segundo con usuario activo" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            advanceTimeBy(3000)
            runCurrent()

            verify(exactly = 3) {
                CredencialApi.comprobarVigencia()
            }
        }
    }

    "55 - No comprueba vigencia periodica sin usuario activo" {
        probarSesion {
            crearViewModel()
            runCurrent()

            advanceTimeBy(3000)
            runCurrent()

            verify(exactly = 0) {
                CredencialApi.comprobarVigencia()
            }
        }
    }

    "56 - Comprobacion periodica detecta vencimiento" {
        probarSesion {
            every {
                CredencialApi.comprobarVigencia()
            } answers {
                vencida.value = true
                false
            }

            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            advanceTimeBy(1000)
            runCurrent()

            vm.usuarioActual.value shouldBe null

            vm.errorLogin.value shouldBe
                    "Tu sesión venció. Inicia sesión nuevamente."
        }
    }

    "57 - Deja de comprobar vigencia despues del cierre" {
        probarSesion {
            val vm = crearViewModel()
            runCurrent()

            vm.iniciarSesion(rutValido, passwordValida)
            runCurrent()

            advanceTimeBy(1000)
            runCurrent()

            vm.cerrarSesion()
            runCurrent()

            advanceTimeBy(3000)
            runCurrent()

            verify(exactly = 1) {
                CredencialApi.comprobarVigencia()
            }
        }
    }
})

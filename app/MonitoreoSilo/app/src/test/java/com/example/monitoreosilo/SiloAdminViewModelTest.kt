package com.example.monitoreosilo

import com.example.monitoreosilo.network.NuevoSiloRequest
import com.example.monitoreosilo.network.ActualizarSiloRequest
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.ui.viewmodel.SiloAdminViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SiloAdminViewModelTest : StringSpec({

    val dispatcher = StandardTestDispatcher()

    beforeTest {
        Dispatchers.setMain(dispatcher)
    }

    afterTest {
        Dispatchers.resetMain()
    }

    "El estado inicial no contiene mensajes ni errores" {

        val repository = mockk<SiloRepository>()
        val viewModel = SiloAdminViewModel(repository)

        viewModel.cargando.value shouldBe false
        viewModel.mensaje.value shouldBe null
        viewModel.error.value shouldBe null
    }

    "Crear un silo correctamente" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.crearSilo(any())
            } returns Result.success(Unit)

            val viewModel = SiloAdminViewModel(repository)

            viewModel.crearSilo(
                idGranja = 1L,
                codigo = "SILO-TEST",
                tipoAlimento = "Maiz",
                capacidadTotal = 1000.0,
                nivelActual = 500.0
            )

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Silo creado correctamente."

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                repository.crearSilo(
                    NuevoSiloRequest(
                        idGranja = 1L,
                        codigo = "SILO-TEST",
                        tipoAlimento = "Maiz",
                        capacidadTotal = 1000.0,
                        nivelActual = 500.0
                    )
                )
            }
        }
    }

    "Crear un silo elimina espacios innecesarios" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.crearSilo(any())
            } returns Result.success(Unit)

            val viewModel = SiloAdminViewModel(repository)

            viewModel.crearSilo(
                1L,
                "  SILO-TEST  ",
                "  Maiz  ",
                1000.0,
                500.0
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crearSilo(
                    NuevoSiloRequest(
                        idGranja = 1L,
                        codigo = "SILO-TEST",
                        tipoAlimento = "Maiz",
                        capacidadTotal = 1000.0,
                        nivelActual = 500.0
                    )
                )
            }
        }
    }

    "Un error al crear el silo se informa al usuario" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.crearSilo(any())
            } returns Result.failure(
                IllegalStateException("Codigo duplicado")
            )

            val viewModel = SiloAdminViewModel(repository)

            viewModel.crearSilo(
                1L,
                "SILO-TEST",
                "Maiz",
                1000.0,
                500.0
            )

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "Codigo duplicado"

            viewModel.mensaje.value shouldBe null
            viewModel.cargando.value shouldBe false
        }
    }

    "Actualizar un silo correctamente" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.actualizarSilo(
                    any(),
                    any(),
                    any()
                )
            } returns Result.success(Unit)

            val viewModel = SiloAdminViewModel(repository)

            viewModel.actualizarSilo(
                id = 1L,
                idGranja = 1L,
                codigo = "SILO-EDITADO",
                tipoAlimento = "Trigo",
                capacidadTotal = 1500.0
            )

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Silo actualizado correctamente."

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                repository.actualizarSilo(
                    1L,
                    1L,
                    ActualizarSiloRequest(
                        codigo = "SILO-EDITADO",
                        tipoAlimento = "Trigo",
                        capacidadTotal = 1500.0
                    )
                )
            }
        }
    }

    "Un error al actualizar el silo se informa al usuario" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.actualizarSilo(
                    any(),
                    any(),
                    any()
                )
            } returns Result.failure(
                IllegalStateException("Capacidad invalida")
            )

            val viewModel = SiloAdminViewModel(repository)

            viewModel.actualizarSilo(
                1L,
                1L,
                "SILO-TEST",
                "Maiz",
                100.0
            )

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "Capacidad invalida"

            viewModel.mensaje.value shouldBe null
            viewModel.cargando.value shouldBe false
        }
    }

    "Eliminar un silo correctamente" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } returns Result.success(Unit)

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Silo eliminado correctamente."

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                repository.eliminarSilo(1L)
            }
        }
    }

    "No se puede eliminar un silo con registros relacionados" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            val mensajeError =
                "No se puede eliminar el silo porque tiene registros relacionados."

            coEvery {
                repository.eliminarSilo(1L)
            } returns Result.failure(
                IllegalStateException(mensajeError)
            )

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe mensajeError
            viewModel.mensaje.value shouldBe null
            viewModel.cargando.value shouldBe false
        }
    }

    "El estado de carga se activa durante una operacion" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
        }
    }

    "No se repite una operacion mientras esta cargando" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            runCurrent()

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.eliminarSilo(1L)
            }
        }
    }

    "Una excepcion inesperada se informa al usuario" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } throws IOException("Sin conexion")

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "No se pudo eliminar el silo. Revisa tu conexión."
            viewModel.mensaje.value shouldBe null
            viewModel.cargando.value shouldBe false
        }
    }

    "Limpiar mensajes elimina la confirmacion anterior" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } returns Result.success(Unit)

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Silo eliminado correctamente."

            viewModel.limpiarMensajes()

            viewModel.mensaje.value shouldBe null
            viewModel.error.value shouldBe null
        }
    }

    "Limpiar mensajes elimina el error anterior" {

        runTest(dispatcher) {

            val repository = mockk<SiloRepository>()

            coEvery {
                repository.eliminarSilo(1L)
            } returns Result.failure(
                IllegalStateException("Error de prueba")
            )

            val viewModel = SiloAdminViewModel(repository)

            viewModel.eliminarSilo(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error de prueba"

            viewModel.limpiarMensajes()

            viewModel.error.value shouldBe null
            viewModel.mensaje.value shouldBe null
        }
    }
})

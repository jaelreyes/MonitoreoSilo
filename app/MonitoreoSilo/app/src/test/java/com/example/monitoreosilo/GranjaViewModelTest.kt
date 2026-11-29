
package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.ui.viewmodel.GranjaViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class GranjaViewModelTest : StringSpec({

    lateinit var dispatcher: StandardTestDispatcherHolder
    lateinit var granjaRepository: GranjaRepository
    lateinit var flujoGranjas: MutableStateFlow<List<Granja>>
    lateinit var viewModel: GranjaViewModel

    val granja1 = Granja(
        id = 1L,
        nombre = "Granja Norte",
        ubicacion = "Melipilla"
    )

    val granja2 = Granja(
        id = 2L,
        nombre = "Granja Sur",
        ubicacion = "Talagante"
    )

    beforeTest {
        dispatcher = StandardTestDispatcherHolder()

        Dispatchers.setMain(dispatcher.value)

        granjaRepository = mockk()

        flujoGranjas = MutableStateFlow(emptyList())

        every {
            granjaRepository.obtenerGranjas()
        } returns flujoGranjas

        viewModel = GranjaViewModel(granjaRepository)
    }

    afterTest {
        viewModel.viewModelScope.cancel()
        dispatcher.value.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    // ESTADOS INICIALES

    "Debe iniciar con una lista vacia de granjas" {
        runTest(dispatcher.value) {
            viewModel.granjas.value shouldBe emptyList<Granja>()
        }
    }

    "Debe iniciar sin estar cargando" {
        runTest(dispatcher.value) {
            viewModel.cargando.value shouldBe false
        }
    }

    "Debe iniciar sin mensajes de error" {
        runTest(dispatcher.value) {
            viewModel.error.value shouldBe null
        }
    }

    // OBSERVACION DE GRANJAS

    "Debe consultar las granjas mediante el Repository" {
        runTest(dispatcher.value) {
            verify(exactly = 1) {
                granjaRepository.obtenerGranjas()
            }
        }
    }

    "Debe mostrar las granjas disponibles en el flujo local" {
        runTest(dispatcher.value) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.granjas.collect()
            }

            runCurrent()

            flujoGranjas.value = listOf(granja1, granja2)

            runCurrent()

            viewModel.granjas.value shouldBe
                    listOf(granja1, granja2)
        }
    }

    "Debe actualizar las granjas cuando cambia el flujo local" {
        runTest(dispatcher.value) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.granjas.collect()
            }

            runCurrent()

            flujoGranjas.value = listOf(granja1)

            runCurrent()

            viewModel.granjas.value shouldBe listOf(granja1)

            flujoGranjas.value = listOf(granja1, granja2)

            runCurrent()

            viewModel.granjas.value shouldBe
                    listOf(granja1, granja2)
        }
    }

    // SINCRONIZACION

    "Debe sincronizar correctamente las granjas" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.success(Unit)

            viewModel.cargarGranjas()

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    "Debe activar el estado cargando durante la sincronizacion" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarGranjas()

            viewModel.cargando.value shouldBe true

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
        }
    }

    "No debe iniciar otra sincronizacion mientras esta cargando" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarGranjas()
            viewModel.cargarGranjas()

            runCurrent()

            viewModel.cargando.value shouldBe true

            viewModel.cargarGranjas()

            advanceUntilIdle()

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }

            viewModel.cargando.value shouldBe false
        }
    }

    // MANEJO DE ERRORES

    "Debe mostrar el mensaje de error entregado por el Repository" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Sin conexion")
            )

            viewModel.cargarGranjas()

            advanceUntilIdle()

            viewModel.error.value shouldBe "Sin conexion"
            viewModel.cargando.value shouldBe false
        }
    }

    "Debe mostrar un mensaje predeterminado si la excepcion no tiene mensaje" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException()
            )

            viewModel.cargarGranjas()

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudieron actualizar las granjas"

            viewModel.cargando.value shouldBe false
        }
    }

    "Debe limpiar el error cuando se solicita" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error de prueba")
            )

            viewModel.cargarGranjas()

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error de prueba"

            viewModel.limpiarError()

            viewModel.error.value shouldBe null
        }
    }

    "Debe limpiar el error anterior al iniciar otra sincronizacion" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error anterior")
            )

            viewModel.cargarGranjas()

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error anterior"

            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.success(Unit)

            viewModel.cargarGranjas()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 2) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    // DISPONIBILIDAD DE DATOS LOCALES

    "Debe mantener disponibles las granjas locales si falla la sincronizacion" {
        runTest(dispatcher.value) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.granjas.collect()
            }

            runCurrent()

            flujoGranjas.value = listOf(granja1, granja2)

            runCurrent()

            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Sin conexion")
            )

            viewModel.cargarGranjas()

            runCurrent()

            viewModel.granjas.value shouldBe
                    listOf(granja1, granja2)

            viewModel.error.value shouldBe "Sin conexion"
            viewModel.cargando.value shouldBe false
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe finalizar el estado cargando cuando se cancela la sincronizacion" {
        runTest(dispatcher.value) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } throws CancellationException("Cancelado")

            viewModel.cargarGranjas()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
        }
    }
})

@OptIn(ExperimentalCoroutinesApi::class)
private class StandardTestDispatcherHolder {
    val value = StandardTestDispatcher()
}

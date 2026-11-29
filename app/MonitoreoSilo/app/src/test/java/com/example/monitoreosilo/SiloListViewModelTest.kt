
package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.ui.viewmodel.SiloListViewModel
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
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class SiloListViewModelTest : StringSpec({

    lateinit var dispatcher: TestDispatcher
    lateinit var siloRepository: SiloRepository
    lateinit var viewModel: SiloListViewModel

    lateinit var flujoGranja1: MutableStateFlow<List<Silo>>
    lateinit var flujoGranja2: MutableStateFlow<List<Silo>>

    val silo1 = Silo(
        id = 1L,
        idGranja = 1L,
        codigo = "SILO-001",
        capacidadTotal = 1000.0,
        nivelActual = 500.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        tipoAlimento = "Maiz"
    )

    val silo2 = Silo(
        id = 2L,
        idGranja = 1L,
        codigo = "SILO-002",
        capacidadTotal = 2000.0,
        nivelActual = 1000.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        tipoAlimento = "Trigo"
    )

    val silo3 = Silo(
        id = 3L,
        idGranja = 2L,
        codigo = "SILO-003",
        capacidadTotal = 1500.0,
        nivelActual = 750.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        tipoAlimento = "Maiz"
    )

    beforeTest {
        dispatcher = StandardTestDispatcher()

        Dispatchers.setMain(dispatcher)

        siloRepository = mockk()

        flujoGranja1 = MutableStateFlow(emptyList())
        flujoGranja2 = MutableStateFlow(emptyList())

        every {
            siloRepository.obtenerSilosPorGranja(1L)
        } returns flujoGranja1

        every {
            siloRepository.obtenerSilosPorGranja(2L)
        } returns flujoGranja2

        viewModel = SiloListViewModel(siloRepository)
    }

    afterTest {
        viewModel.viewModelScope.cancel()
        dispatcher.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    // ESTADOS INICIALES

    "Debe iniciar con una lista vacia de silos" {
        runTest(dispatcher) {
            viewModel.silos.value shouldBe emptyList<Silo>()
        }
    }

    "Debe iniciar sin estar cargando" {
        runTest(dispatcher) {
            viewModel.cargando.value shouldBe false
        }
    }

    "Debe iniciar sin mensajes de error" {
        runTest(dispatcher) {
            viewModel.error.value shouldBe null
        }
    }

    "Debe iniciar sin una fecha de sincronizacion" {
        runTest(dispatcher) {
            viewModel.ultimaSincronizacion.value shouldBe null
        }
    }

    // VALIDACION DE GRANJAS

    "No debe sincronizar cuando el identificador de granja es cero" {
        runTest(dispatcher) {
            viewModel.cargarSilos(0L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }
        }
    }

    "No debe sincronizar cuando el identificador de granja es negativo" {
        runTest(dispatcher) {
            viewModel.cargarSilos(-1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }
        }
    }

    // OBSERVACION DE SILOS

    "Debe mantener la lista vacia mientras no exista una granja seleccionada" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            runCurrent()

            viewModel.silos.value shouldBe emptyList<Silo>()

            verify(exactly = 0) {
                siloRepository.obtenerSilosPorGranja(any())
            }
        }
    }

    "Debe mostrar los silos de la granja seleccionada" {
        runTest(dispatcher) {
            flujoGranja1.value = listOf(silo1, silo2)

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.cargarSilos(1L)

            runCurrent()

            viewModel.silos.value shouldBe listOf(
                silo1,
                silo2
            )

            verify(exactly = 1) {
                siloRepository.obtenerSilosPorGranja(1L)
            }
        }
    }

    "Debe actualizar la lista cuando cambian los datos locales" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.cargarSilos(1L)

            runCurrent()

            flujoGranja1.value = listOf(silo1)

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo1)

            flujoGranja1.value = listOf(silo1, silo2)

            runCurrent()

            viewModel.silos.value shouldBe listOf(
                silo1,
                silo2
            )
        }
    }

    "Debe mostrar solamente los silos de la nueva granja seleccionada" {
        runTest(dispatcher) {
            flujoGranja1.value = listOf(silo1, silo2)
            flujoGranja2.value = listOf(silo3)

            coEvery {
                siloRepository.sincronizarSilosPorGranja(any())
            } returns Result.success(Unit)

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.cargarSilos(1L)

            runCurrent()

            viewModel.silos.value shouldBe listOf(
                silo1,
                silo2
            )

            viewModel.cargarSilos(2L)

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo3)

            // Un cambio en la granja anterior no debe
            // modificar los silos de la granja actual.

            flujoGranja1.value = listOf(silo1)

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo3)

            verify(exactly = 1) {
                siloRepository.obtenerSilosPorGranja(1L)
            }

            verify(exactly = 1) {
                siloRepository.obtenerSilosPorGranja(2L)
            }
        }
    }

    // SINCRONIZACION

    "Debe sincronizar correctamente los silos" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            (
                    viewModel.ultimaSincronizacion.value != null
                    ) shouldBe true

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }
        }
    }

    "Debe activar el estado cargando durante la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarSilos(1L)

            viewModel.cargando.value shouldBe true

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
        }
    }

    "No debe repetir una sincronizacion de la misma granja mientras esta cargando" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarSilos(1L)
            viewModel.cargarSilos(1L)

            runCurrent()

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            viewModel.cargando.value shouldBe false
        }
    }

    "Debe permitir actualizar nuevamente la misma granja al finalizar la carga" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            coVerify(exactly = 2) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            viewModel.cargando.value shouldBe false
        }
    }

    // MANEJO DE ERRORES

    "Debe mostrar el mensaje de error entregado por el Repository" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Sin conexion")
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Sin conexion"
            viewModel.cargando.value shouldBe false
            viewModel.ultimaSincronizacion.value shouldBe null
        }
    }

    "Debe mostrar un mensaje predeterminado si la excepcion no tiene mensaje" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException()
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudieron actualizar los silos."

            viewModel.cargando.value shouldBe false
        }
    }

    "Debe manejar una excepcion inesperada durante la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } throws IllegalStateException(
                "Error inesperado"
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo completar la actualización de los silos."

            viewModel.cargando.value shouldBe false
        }
    }

    "Debe limpiar el mensaje de error cuando se solicita" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Error de prueba")
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error de prueba"

            viewModel.limpiarError()

            viewModel.error.value shouldBe null
        }
    }

    "Debe limpiar el error anterior al iniciar otra sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Error anterior")
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error anterior"

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            viewModel.cargarSilos(1L)

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false
        }
    }

    // ULTIMA SINCRONIZACION

    "Debe conservar la ultima sincronizacion exitosa si falla una actualizacion de la misma granja" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            val fechaAnterior =
                viewModel.ultimaSincronizacion.value

            (fechaAnterior != null) shouldBe true

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Sin conexion")
            )

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.ultimaSincronizacion.value shouldBe
                    fechaAnterior

            viewModel.error.value shouldBe "Sin conexion"
        }
    }

    "Debe reiniciar la ultima sincronizacion cuando cambia la granja" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.success(Unit)

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            (
                    viewModel.ultimaSincronizacion.value != null
                    ) shouldBe true

            coEvery {
                siloRepository.sincronizarSilosPorGranja(2L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarSilos(2L)

            viewModel.ultimaSincronizacion.value shouldBe null

            runCurrent()

            viewModel.ultimaSincronizacion.value shouldBe null

            advanceUntilIdle()

            (
                    viewModel.ultimaSincronizacion.value != null
                    ) shouldBe true

            viewModel.cargando.value shouldBe false
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe finalizar el estado cargando cuando se cancela la sincronizacion actual" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } throws CancellationException("Cancelado")

            viewModel.cargarSilos(1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.ultimaSincronizacion.value shouldBe null
        }
    }

    "Debe cancelar la solicitud anterior sin alterar el estado de carga de la nueva granja" {
        runTest(dispatcher) {
            var solicitudCancelada = false

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } coAnswers {
                try {
                    delay(5000)
                    Result.success(Unit)
                } catch (e: CancellationException) {
                    solicitudCancelada = true
                    throw e
                }
            }

            coEvery {
                siloRepository.sincronizarSilosPorGranja(2L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarSilos(1L)

            runCurrent()

            viewModel.cargando.value shouldBe true

            viewModel.cargarSilos(2L)

            runCurrent()

            solicitudCancelada shouldBe true

            viewModel.cargando.value shouldBe true
            viewModel.error.value shouldBe null

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            (
                    viewModel.ultimaSincronizacion.value != null
                    ) shouldBe true

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }
})

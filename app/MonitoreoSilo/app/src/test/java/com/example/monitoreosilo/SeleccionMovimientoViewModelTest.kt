
package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.ui.viewmodel.SeleccionMovimientoViewModel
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
class SeleccionMovimientoViewModelTest : StringSpec({

    lateinit var dispatcher: TestDispatcher
    lateinit var granjaRepository: GranjaRepository
    lateinit var siloRepository: SiloRepository
    lateinit var viewModel: SeleccionMovimientoViewModel

    lateinit var flujoGranjas: MutableStateFlow<List<Granja>>
    lateinit var flujoSilos1: MutableStateFlow<List<Silo>>
    lateinit var flujoSilos2: MutableStateFlow<List<Silo>>

    val fecha = LocalDateTime.parse(
        "2026-10-20T10:00:00"
    )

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

    val operario = Usuario(
        id = 1L,
        rut = "11111111-1",
        nombre = "Operario de prueba",
        rol = RolUsuario.OPERARIO,
        idGranja = 1L
    )

    val supervisor = Usuario(
        id = 2L,
        rut = "22222222-2",
        nombre = "Supervisor de prueba",
        rol = RolUsuario.SUPERVISOR,
        idGranja = 1L
    )

    val jefatura = Usuario(
        id = 3L,
        rut = "33333333-3",
        nombre = "Jefatura de prueba",
        rol = RolUsuario.JEFATURA,
        idGranja = 1L
    )

    val silo1 = Silo(
        id = 1L,
        idGranja = 1L,
        codigo = "SILO-001",
        capacidadTotal = 1000.0,
        nivelActual = 500.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = fecha,
        tipoAlimento = "Maiz"
    )

    val silo2 = Silo(
        id = 2L,
        idGranja = 1L,
        codigo = "SILO-002",
        capacidadTotal = 1500.0,
        nivelActual = 750.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = fecha,
        tipoAlimento = "Trigo"
    )

    val silo3 = Silo(
        id = 3L,
        idGranja = 2L,
        codigo = "SILO-003",
        capacidadTotal = 2000.0,
        nivelActual = 1000.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = fecha,
        tipoAlimento = "Maiz"
    )

    beforeTest {
        dispatcher = StandardTestDispatcher()

        Dispatchers.setMain(dispatcher)

        granjaRepository = mockk()
        siloRepository = mockk()

        flujoGranjas = MutableStateFlow(
            listOf(granja1, granja2)
        )

        flujoSilos1 = MutableStateFlow(
            listOf(silo1, silo2)
        )

        flujoSilos2 = MutableStateFlow(
            listOf(silo3)
        )

        every {
            granjaRepository.obtenerGranjas()
        } returns flujoGranjas

        every {
            siloRepository.obtenerSilosPorGranja(1L)
        } returns flujoSilos1

        every {
            siloRepository.obtenerSilosPorGranja(2L)
        } returns flujoSilos2

        coEvery {
            granjaRepository.sincronizarGranjas()
        } returns Result.success(Unit)

        coEvery {
            siloRepository.sincronizarSilosPorGranja(any())
        } returns Result.success(Unit)

        viewModel = SeleccionMovimientoViewModel(
            granjaRepository,
            siloRepository
        )
    }

    afterTest {
        viewModel.viewModelScope.cancel()
        dispatcher.scheduler.runCurrent()
        Dispatchers.resetMain()
    }

    // ==========================================
    // ESTADOS INICIALES
    // ==========================================

    "01 - Debe iniciar con los estados correctos" {
        runTest(dispatcher) {
            viewModel.idGranja.value shouldBe 0L
            viewModel.idSilo.value shouldBe null
            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.granjas.value shouldBe emptyList<Granja>()
            viewModel.silos.value shouldBe emptyList<Silo>()
        }
    }

    "02 - Debe mostrar las granjas disponibles" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.granjas.collect()
            }

            runCurrent()

            viewModel.granjas.value shouldBe
                    listOf(granja1, granja2)
        }
    }

    "03 - Debe mantener los silos vacios sin una granja seleccionada" {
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

    // ==========================================
    // INICIALIZACION SEGUN EL ROL
    // ==========================================

    "04 - Debe utilizar la granja asignada al operario" {
        runTest(dispatcher) {
            viewModel.iniciar(operario, 2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L
            viewModel.idSilo.value shouldBe null

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }

    "05 - Debe utilizar la granja inicial valida para jefatura" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 2L

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }

    "06 - Debe utilizar la granja asignada a jefatura si el identificador inicial es cero" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 0L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }
        }
    }

    "07 - Debe utilizar la granja asignada si el identificador inicial es negativo" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, -1L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L
        }
    }

    "08 - No debe sincronizar cuando el usuario es supervisor" {
        runTest(dispatcher) {
            viewModel.iniciar(supervisor, 2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 2L
            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }
        }
    }

    "09 - No debe reinicializar al mismo usuario" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.iniciar(jefatura, 2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    "10 - Debe reiniciar la seleccion cuando cambia el usuario" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(operario, 1L)

            runCurrent()

            viewModel.seleccionarSilo(1L)

            viewModel.idSilo.value shouldBe 1L

            viewModel.iniciar(jefatura, 2L)

            runCurrent()

            viewModel.idGranja.value shouldBe 2L
            viewModel.idSilo.value shouldBe null
            viewModel.silos.value shouldBe listOf(silo3)
        }
    }

    // ==========================================
    // SELECCION DE GRANJAS
    // ==========================================

    "11 - No debe seleccionar una granja sin usuario inicializado" {
        runTest(dispatcher) {
            viewModel.seleccionarGranja(2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 0L

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    "12 - No debe permitir cambiar de granja al operario" {
        runTest(dispatcher) {
            viewModel.iniciar(operario, 1L)

            advanceUntilIdle()

            viewModel.seleccionarGranja(2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }

    "13 - No debe permitir cambiar de granja al supervisor" {
        runTest(dispatcher) {
            viewModel.iniciar(supervisor, 1L)

            advanceUntilIdle()

            viewModel.seleccionarGranja(2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    "14 - Debe permitir cambiar de granja a jefatura" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.seleccionarGranja(2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 2L

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }

    "15 - No debe seleccionar identificadores de granja invalidos" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.seleccionarGranja(0L)
            viewModel.seleccionarGranja(-1L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 1L

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    "16 - No debe sincronizar nuevamente al seleccionar la misma granja" {
        runTest(dispatcher) {
            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.seleccionarGranja(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }
        }
    }

    "17 - Debe limpiar el silo seleccionado cuando cambia la granja" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(jefatura, 1L)

            runCurrent()

            viewModel.seleccionarSilo(1L)

            viewModel.idSilo.value shouldBe 1L

            viewModel.seleccionarGranja(2L)

            viewModel.idSilo.value shouldBe null

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo3)
        }
    }

    // ==========================================
    // OBSERVACION Y SELECCION DE SILOS
    // ==========================================

    "18 - Debe mostrar los silos de la granja seleccionada" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(operario, 1L)

            runCurrent()

            viewModel.silos.value shouldBe
                    listOf(silo1, silo2)

            verify(exactly = 1) {
                siloRepository.obtenerSilosPorGranja(1L)
            }
        }
    }

    "19 - Debe actualizar los silos cuando cambia el flujo local" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(jefatura, 1L)

            runCurrent()

            flujoSilos1.value = listOf(silo1)

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo1)

            flujoSilos1.value = listOf(silo1, silo2)

            runCurrent()

            viewModel.silos.value shouldBe
                    listOf(silo1, silo2)
        }
    }

    "20 - Debe dejar de observar los silos de la granja anterior" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(jefatura, 1L)

            runCurrent()

            viewModel.seleccionarGranja(2L)

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo3)

            flujoSilos1.value = emptyList()

            runCurrent()

            viewModel.silos.value shouldBe listOf(silo3)
        }
    }

    "21 - Debe seleccionar un silo valido de la granja actual" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(operario, 1L)

            runCurrent()

            viewModel.seleccionarSilo(1L)

            viewModel.idSilo.value shouldBe 1L

            viewModel.seleccionarSilo(2L)

            viewModel.idSilo.value shouldBe 2L
        }
    }

    "22 - No debe seleccionar un silo inexistente" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(operario, 1L)

            runCurrent()

            viewModel.seleccionarSilo(999L)

            viewModel.idSilo.value shouldBe null

            viewModel.seleccionarSilo(1L)
            viewModel.seleccionarSilo(999L)

            viewModel.idSilo.value shouldBe 1L
        }
    }

    "23 - No debe seleccionar un silo perteneciente a otra granja" {
        runTest(dispatcher) {
            // Simula una lista local con datos inconsistentes.
            flujoSilos1.value = listOf(silo1, silo3)

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.silos.collect()
            }

            viewModel.iniciar(operario, 1L)

            runCurrent()

            viewModel.silos.value shouldBe
                    listOf(silo1, silo3)

            viewModel.seleccionarSilo(3L)

            viewModel.idSilo.value shouldBe null

            viewModel.seleccionarSilo(1L)

            viewModel.idSilo.value shouldBe 1L
        }
    }

    // ==========================================
    // SINCRONIZACION
    // ==========================================

    "24 - No debe actualizar sin un usuario inicializado" {
        runTest(dispatcher) {
            viewModel.actualizar()

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }
        }
    }

    "25 - No debe actualizar cuando la granja asignada es invalida" {
        runTest(dispatcher) {
            val usuarioSinGranja = operario.copy(
                idGranja = 0L
            )

            viewModel.iniciar(usuarioSinGranja, 2L)

            advanceUntilIdle()

            viewModel.idGranja.value shouldBe 0L
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }
        }
    }

    "26 - Debe sincronizar correctamente ambos Repository" {
        runTest(dispatcher) {
            viewModel.iniciar(operario, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }
        }
    }

    "27 - Debe activar el estado cargando durante la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.iniciar(jefatura, 1L)

            viewModel.cargando.value shouldBe true

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
        }
    }

    // ==========================================
    // MANEJO DE ERRORES
    // ==========================================

    "28 - Debe mostrar el error de sincronizacion de granjas" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error granjas")
            )

            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error granjas"
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }
        }
    }

    "29 - Debe mostrar el error de sincronizacion de silos" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Error silos")
            )

            viewModel.iniciar(operario, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error silos"
            viewModel.cargando.value shouldBe false
        }
    }

    "30 - Debe acumular los errores de ambos Repository" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error granjas")
            )

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Error silos")
            )

            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "Error granjas\nError silos"

            viewModel.cargando.value shouldBe false
        }
    }

    "31 - Debe utilizar mensajes predeterminados si las excepciones no tienen mensaje" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException()
            )

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException()
            )

            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe listOf(
                "No se pudieron actualizar las granjas.",
                "No se pudieron actualizar los silos."
            ).joinToString("\n")

            viewModel.cargando.value shouldBe false
        }
    }

    "32 - Debe manejar una excepcion inesperada" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } throws IllegalStateException(
                "Error inesperado"
            )

            viewModel.iniciar(operario, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo actualizar la selección."

            viewModel.cargando.value shouldBe false
        }
    }

    "33 - Debe limpiar los errores y permitir reintentar la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error anterior")
            )

            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error anterior"

            viewModel.limpiarError()

            viewModel.error.value shouldBe null

            // Provocamos nuevamente el error.
            viewModel.actualizar()

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error anterior"

            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.success(Unit)

            viewModel.actualizar()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 3) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    // ==========================================
    // CANCELACION DE CORRUTINAS
    // ==========================================

    "34 - Debe finalizar el estado cargando si se cancela la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } throws CancellationException("Cancelado")

            viewModel.iniciar(jefatura, 1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
        }
    }

    "35 - Debe cancelar la solicitud anterior al cambiar de granja" {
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

            viewModel.iniciar(jefatura, 1L)

            runCurrent()

            viewModel.cargando.value shouldBe true

            viewModel.seleccionarGranja(2L)

            runCurrent()

            solicitudCancelada shouldBe true

            viewModel.idGranja.value shouldBe 2L
            viewModel.cargando.value shouldBe true
            viewModel.error.value shouldBe null

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(2L)
            }
        }
    }
})

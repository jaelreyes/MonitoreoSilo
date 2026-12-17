
package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.SeguimientoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.network.NuevoSeguimientoRequest
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.SeguimientoRepository
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.ui.viewmodel.SeguimientoViewModel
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
class SeguimientoViewModelTest : StringSpec({

    lateinit var dispatcher: TestDispatcher

    lateinit var repository: SeguimientoRepository
    lateinit var siloRepository: SiloRepository
    lateinit var granjaRepository: GranjaRepository

    lateinit var viewModel: SeguimientoViewModel

    lateinit var flujoCasos1: MutableStateFlow<List<SeguimientoSilo>>
    lateinit var flujoCasos2: MutableStateFlow<List<SeguimientoSilo>>

    lateinit var flujoSilo1: MutableStateFlow<Silo?>
    lateinit var flujoSilo2: MutableStateFlow<Silo?>

    lateinit var flujoGranjas: MutableStateFlow<List<Granja>>

    lateinit var caso1: SeguimientoSilo
    lateinit var caso2: SeguimientoSilo

    val fecha = LocalDateTime.parse(
        "2026-10-20T10:00:00"
    )

    val fechaProgramada = LocalDateTime.now().plusDays(2).toString()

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
        idGranja = 2L,
        codigo = "SILO-002",
        capacidadTotal = 2000.0,
        nivelActual = 1000.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion = fecha,
        tipoAlimento = "Trigo"
    )

    beforeTest {
        dispatcher = StandardTestDispatcher()

        Dispatchers.setMain(dispatcher)

        repository = mockk()
        siloRepository = mockk()
        granjaRepository = mockk()

        caso1 = mockk<SeguimientoSilo>()
        caso2 = mockk<SeguimientoSilo>()

        flujoCasos1 = MutableStateFlow(
            listOf(caso1)
        )

        flujoCasos2 = MutableStateFlow(
            listOf(caso2)
        )

        flujoSilo1 = MutableStateFlow(silo1)
        flujoSilo2 = MutableStateFlow(silo2)

        flujoGranjas = MutableStateFlow(
            listOf(granja1, granja2)
        )

        every {
            repository.obtener(1L)
        } returns flujoCasos1

        every {
            repository.obtener(2L)
        } returns flujoCasos2

        every {
            siloRepository.obtenerSiloPorId(1L)
        } returns flujoSilo1

        every {
            siloRepository.obtenerSiloPorId(2L)
        } returns flujoSilo2

        every {
            granjaRepository.obtenerGranjas()
        } returns flujoGranjas

        coEvery {
            repository.sincronizar(any())
        } returns Result.success(Unit)

        coEvery {
            repository.crear(any())
        } returns Result.success(Unit)

        coEvery {
            repository.cerrar(any(), any())
        } returns Result.success(Unit)

        viewModel = SeguimientoViewModel(
            repository,
            siloRepository,
            granjaRepository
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
            viewModel.ocupado.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.mensaje.value shouldBe null

            viewModel.casos.value shouldBe
                    emptyList<SeguimientoSilo>()

            viewModel.encabezado.value shouldBe ""
        }
    }

    "02 - No debe consultar casos sin un silo seleccionado" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.casos.collect()
            }

            runCurrent()

            viewModel.casos.value shouldBe
                    emptyList<SeguimientoSilo>()

            verify(exactly = 0) {
                repository.obtener(any())
            }
        }
    }

    "03 - Debe mantener el encabezado vacio sin un silo seleccionado" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            runCurrent()

            viewModel.encabezado.value shouldBe ""

            verify(exactly = 0) {
                siloRepository.obtenerSiloPorId(any())
            }
        }
    }

    // ==========================================
    // CARGA DE SEGUIMIENTOS
    // ==========================================

    "04 - Debe sincronizar los casos del silo seleccionado" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.sincronizar(1L)
            }

            viewModel.ocupado.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.mensaje.value shouldBe null
        }
    }

    "05 - No debe cargar un silo con identificador cero" {
        runTest(dispatcher) {
            viewModel.cargar(0L)

            advanceUntilIdle()

            coVerify(exactly = 0) {
                repository.sincronizar(any())
            }

            viewModel.ocupado.value shouldBe false
        }
    }

    "06 - No debe cargar un silo con identificador negativo" {
        runTest(dispatcher) {
            viewModel.cargar(-1L)

            advanceUntilIdle()

            coVerify(exactly = 0) {
                repository.sincronizar(any())
            }
        }
    }

    "07 - Debe mostrar los casos almacenados del silo" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.casos.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.casos.value shouldBe listOf(caso1)

            verify(exactly = 1) {
                repository.obtener(1L)
            }
        }
    }

    "08 - Debe actualizar los casos cuando cambia el flujo local" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.casos.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            flujoCasos1.value = emptyList()

            runCurrent()

            viewModel.casos.value shouldBe
                    emptyList<SeguimientoSilo>()

            flujoCasos1.value = listOf(caso1)

            runCurrent()

            viewModel.casos.value shouldBe listOf(caso1)
        }
    }

    "09 - Debe cambiar los casos al seleccionar otro silo" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.casos.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.casos.value shouldBe listOf(caso1)

            viewModel.cargar(2L)

            runCurrent()

            viewModel.casos.value shouldBe listOf(caso2)

            flujoCasos1.value = emptyList()

            runCurrent()

            viewModel.casos.value shouldBe listOf(caso2)

            coVerify(exactly = 1) {
                repository.sincronizar(2L)
            }
        }
    }

    "10 - Debe mantener el estado ocupado durante la carga" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargar(1L)

            viewModel.ocupado.value shouldBe true

            runCurrent()

            viewModel.ocupado.value shouldBe true

            advanceUntilIdle()

            viewModel.ocupado.value shouldBe false
        }
    }

    "11 - No debe iniciar otra carga mientras esta ocupado" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.cargar(1L)
            viewModel.cargar(2L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.sincronizar(1L)
            }

            coVerify(exactly = 0) {
                repository.sincronizar(2L)
            }

            viewModel.ocupado.value shouldBe false
        }
    }

    // ==========================================
    // ENCABEZADO
    // ==========================================

    "12 - Debe mostrar el nombre de la granja y codigo del silo" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.encabezado.value shouldBe
                    "Granja Norte · SILO-001"
        }
    }

    "13 - Debe mostrar el identificador de la granja si no existe en el catalogo" {
        runTest(dispatcher) {
            flujoGranjas.value = listOf(granja2)

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.encabezado.value shouldBe
                    "Granja #1 · SILO-001"
        }
    }

    "14 - Debe mostrar el identificador del silo si no existe localmente" {
        runTest(dispatcher) {
            flujoSilo1.value = null

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.encabezado.value shouldBe "Silo #1"
        }
    }

    "15 - Debe actualizar el encabezado cuando cambia el nombre de la granja" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            flujoGranjas.value = listOf(
                granja1.copy(nombre = "Granja Actualizada"),
                granja2
            )

            runCurrent()

            viewModel.encabezado.value shouldBe
                    "Granja Actualizada · SILO-001"
        }
    }

    "16 - Debe actualizar el encabezado al cambiar de silo" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.encabezado.collect()
            }

            viewModel.cargar(1L)

            runCurrent()

            viewModel.encabezado.value shouldBe
                    "Granja Norte · SILO-001"

            viewModel.cargar(2L)

            runCurrent()

            viewModel.encabezado.value shouldBe
                    "Granja Sur · SILO-002"
        }
    }

    // ==========================================
    // CREACION DE PROBLEMAS
    // ==========================================

    "17 - No debe crear un seguimiento sin un silo seleccionado" {
        runTest(dispatcher) {
            viewModel.crear(
                "PROBLEMA",
                "Problema de prueba",
                null
            )

            advanceUntilIdle()

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "18 - No debe aceptar una descripcion vacia" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear("PROBLEMA", "", null)

            viewModel.error.value shouldBe
                    "Ingresa una descripción de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "19 - No debe aceptar una descripcion compuesta solo por espacios" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear("PROBLEMA", "   ", null)

            viewModel.error.value shouldBe
                    "Ingresa una descripción de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "20 - No debe aceptar una descripcion superior a 500 caracteres" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "PROBLEMA",
                "a".repeat(501),
                null
            )

            viewModel.error.value shouldBe
                    "Ingresa una descripción de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "21 - Debe aceptar una descripcion de exactamente 500 caracteres" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            val descripcion = "a".repeat(500)

            viewModel.crear(
                "PROBLEMA",
                " $descripcion ",
                null
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(
                    NuevoSeguimientoRequest(
                        1L,
                        "PROBLEMA",
                        descripcion,
                        null,
                        null
                    )
                )
            }

            viewModel.mensaje.value shouldBe
                    "Problema reportado."
        }
    }

    "22 - Debe crear un problema eliminando espacios e ignorando datos de reposicion" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "PROBLEMA",
                "  Revisar sensor del silo  ",
                fechaProgramada,
                "250"
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(
                    NuevoSeguimientoRequest(
                        1L,
                        "PROBLEMA",
                        "Revisar sensor del silo",
                        null,
                        null
                    )
                )
            }

            viewModel.mensaje.value shouldBe
                    "Problema reportado."

            viewModel.error.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    // ==========================================
    // VALIDACION DE REPOSICIONES
    // ==========================================

    "23 - Debe crear una reposicion con una cantidad entera" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "250"
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(
                    NuevoSeguimientoRequest(
                        1L,
                        "REPOSICION",
                        "Reponer alimento",
                        fechaProgramada,
                        250.0
                    )
                )
            }

            viewModel.mensaje.value shouldBe
                    "Reposición programada."
        }
    }

    "24 - Debe aceptar una cantidad decimal con punto" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "250.5"
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(
                    NuevoSeguimientoRequest(
                        1L,
                        "REPOSICION",
                        "Reponer alimento",
                        fechaProgramada,
                        250.5
                    )
                )
            }
        }
    }

    "25 - Debe aceptar una cantidad decimal con coma y espacios" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "  Reponer alimento  ",
                fechaProgramada,
                " 250,5 "
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(
                    NuevoSeguimientoRequest(
                        1L,
                        "REPOSICION",
                        "Reponer alimento",
                        fechaProgramada,
                        250.5
                    )
                )
            }

            viewModel.mensaje.value shouldBe
                    "Reposición programada."
        }
    }

    "26 - No debe aceptar una cantidad vacia" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada
            )

            viewModel.error.value shouldBe
                    "Ingresa la cantidad a reponer en kilos, mayor a cero."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "27 - No debe aceptar una cantidad no numerica" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "abc"
            )

            viewModel.error.value shouldBe
                    "Ingresa la cantidad a reponer en kilos, mayor a cero."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "28 - No debe aceptar una cantidad igual a cero" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "0"
            )

            viewModel.error.value shouldBe
                    "Ingresa la cantidad a reponer en kilos, mayor a cero."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "29 - No debe aceptar una cantidad negativa" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "-100"
            )

            viewModel.error.value shouldBe
                    "Ingresa la cantidad a reponer en kilos, mayor a cero."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "30 - No debe aceptar una cantidad NaN" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "REPOSICION",
                "Reponer alimento",
                fechaProgramada,
                "NaN"
            )

            viewModel.error.value shouldBe
                    "Ingresa la cantidad a reponer en kilos, mayor a cero."

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    "31 - No debe aceptar cantidades infinitas" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            listOf(
                "Infinity",
                "-Infinity",
                "1e309"
            ).forEach { cantidad ->

                viewModel.crear(
                    "REPOSICION",
                    "Reponer alimento",
                    fechaProgramada,
                    cantidad
                )

                viewModel.error.value shouldBe
                        "Ingresa la cantidad a reponer en kilos, mayor a cero."
            }

            coVerify(exactly = 0) {
                repository.crear(any())
            }
        }
    }

    // ==========================================
    // CIERRE DE SEGUIMIENTOS
    // ==========================================

    "32 - No debe cerrar un seguimiento con respuesta vacia" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.cerrar(10L, "")

            viewModel.error.value shouldBe
                    "Ingresa una respuesta de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.cerrar(any(), any())
            }
        }
    }

    "33 - No debe cerrar un seguimiento con una respuesta de solo espacios" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.cerrar(10L, "   ")

            viewModel.error.value shouldBe
                    "Ingresa una respuesta de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.cerrar(any(), any())
            }
        }
    }

    "34 - No debe aceptar una respuesta superior a 500 caracteres" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.cerrar(
                10L,
                "a".repeat(501)
            )

            viewModel.error.value shouldBe
                    "Ingresa una respuesta de 1 a 500 caracteres."

            coVerify(exactly = 0) {
                repository.cerrar(any(), any())
            }
        }
    }

    "35 - Debe aceptar una respuesta de exactamente 500 caracteres" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            val respuesta = "a".repeat(500)

            viewModel.cerrar(
                10L,
                " $respuesta "
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.cerrar(10L, respuesta)
            }

            viewModel.mensaje.value shouldBe
                    "Seguimiento actualizado."
        }
    }

    "36 - Debe cerrar un seguimiento eliminando espacios innecesarios" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.cerrar(
                10L,
                "  Problema solucionado  "
            )

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.cerrar(
                    10L,
                    "Problema solucionado"
                )
            }

            viewModel.mensaje.value shouldBe
                    "Seguimiento actualizado."

            viewModel.error.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    // ==========================================
    // MANEJO DE ERRORES
    // ==========================================

    "37 - Debe mostrar el error al sincronizar seguimientos" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } returns Result.failure(
                IllegalStateException("Error de conexion")
            )

            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "Error de conexion"

            viewModel.mensaje.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    "38 - Debe mostrar el error al crear un seguimiento" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            coEvery {
                repository.crear(any())
            } returns Result.failure(
                IllegalStateException("No se pudo crear")
            )

            viewModel.crear(
                "PROBLEMA",
                "Revisar sensor",
                null
            )

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo crear"

            viewModel.mensaje.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    "39 - Debe mostrar el error al cerrar un seguimiento" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            coEvery {
                repository.cerrar(any(), any())
            } returns Result.failure(
                IllegalStateException("No se pudo cerrar")
            )

            viewModel.cerrar(
                10L,
                "Problema solucionado"
            )

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo cerrar"

            viewModel.mensaje.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    "40 - Debe utilizar el mensaje predeterminado si la excepcion no tiene mensaje" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } returns Result.failure(
                IllegalStateException()
            )

            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo completar la operación."

            viewModel.ocupado.value shouldBe false
        }
    }

    "41 - Debe manejar una excepcion inesperada" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } throws IllegalStateException(
                "Error inesperado"
            )

            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo completar la operación."

            viewModel.mensaje.value shouldBe null
            viewModel.ocupado.value shouldBe false
        }
    }

    // ==========================================
    // MENSAJES Y OPERACIONES SIMULTANEAS
    // ==========================================

    "42 - Debe limpiar el mensaje de confirmacion" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "PROBLEMA",
                "Revisar sensor",
                null
            )

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Problema reportado."

            viewModel.limpiarMensaje()

            viewModel.mensaje.value shouldBe null
        }
    }

    "43 - Debe limpiar errores y mensajes al iniciar nuevas operaciones" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.crear(
                "PROBLEMA",
                "Revisar sensor",
                null
            )

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Problema reportado."

            viewModel.crear(
                "PROBLEMA",
                "",
                null
            )

            viewModel.error.value shouldBe
                    "Ingresa una descripción de 1 a 500 caracteres."

            coEvery {
                repository.cerrar(any(), any())
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cerrar(
                10L,
                "Problema solucionado"
            )

            viewModel.error.value shouldBe null
            viewModel.mensaje.value shouldBe null
            viewModel.ocupado.value shouldBe true

            advanceUntilIdle()

            viewModel.mensaje.value shouldBe
                    "Seguimiento actualizado."

            viewModel.ocupado.value shouldBe false
        }
    }

    "44 - No debe ejecutar operaciones simultaneas mientras esta ocupado" {
        runTest(dispatcher) {
            viewModel.cargar(1L)

            advanceUntilIdle()

            coEvery {
                repository.crear(any())
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.crear(
                "PROBLEMA",
                "Primer problema",
                null
            )

            runCurrent()

            viewModel.ocupado.value shouldBe true

            viewModel.crear(
                "PROBLEMA",
                "Segundo problema",
                null
            )

            viewModel.cerrar(
                10L,
                "Problema solucionado"
            )

            viewModel.cargar(2L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.crear(any())
            }

            coVerify(exactly = 0) {
                repository.cerrar(any(), any())
            }

            coVerify(exactly = 0) {
                repository.sincronizar(2L)
            }

            viewModel.ocupado.value shouldBe false

            viewModel.mensaje.value shouldBe
                    "Problema reportado."
        }
    }

    // ==========================================
    // CANCELACION DE CORRUTINAS
    // ==========================================

    "45 - Debe finalizar el estado ocupado cuando se cancela una operacion" {
        runTest(dispatcher) {
            coEvery {
                repository.sincronizar(1L)
            } throws CancellationException(
                "Operacion cancelada"
            )

            viewModel.cargar(1L)

            advanceUntilIdle()

            viewModel.ocupado.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.mensaje.value shouldBe null
        }
    }
})

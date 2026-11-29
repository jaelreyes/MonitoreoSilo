
package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.SiloRepository
import com.example.monitoreosilo.ui.viewmodel.AlertaViewModel
import com.example.monitoreosilo.ui.viewmodel.AlertaDetalleUi
import com.example.monitoreosilo.ui.viewmodel.FiltroAlertas
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
class AlertaViewModelTest : StringSpec({

    lateinit var dispatcher: TestDispatcher

    lateinit var alertaRepository: AlertaRepository
    lateinit var siloRepository: SiloRepository
    lateinit var granjaRepository: GranjaRepository

    lateinit var viewModel: AlertaViewModel

    lateinit var flujoGranjas: MutableStateFlow<List<Granja>>
    lateinit var flujoSilos1: MutableStateFlow<List<Silo>>
    lateinit var flujoSilos2: MutableStateFlow<List<Silo>>
    lateinit var flujoAlertas1: MutableStateFlow<List<Alerta>>
    lateinit var flujoAlertas2: MutableStateFlow<List<Alerta>>

    val fecha = LocalDateTime.parse("2026-10-20T10:00:00")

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
        nivelActual = 100.0,
        estadoSilo = EstadoSilo.CRITICO,
        fechaActualizacion = fecha,
        tipoAlimento = "Maiz"
    )

    val silo2 = Silo(
        id = 2L,
        idGranja = 1L,
        codigo = "SILO-002",
        capacidadTotal = 1000.0,
        nivelActual = 250.0,
        estadoSilo = EstadoSilo.ADVERTENCIA,
        fechaActualizacion = fecha,
        tipoAlimento = "Trigo"
    )

    val silo3 = Silo(
        id = 3L,
        idGranja = 2L,
        codigo = "SILO-003",
        capacidadTotal = 1500.0,
        nivelActual = 100.0,
        estadoSilo = EstadoSilo.CRITICO,
        fechaActualizacion = fecha,
        tipoAlimento = "Maiz"
    )

    val alerta1 = Alerta(
        id = 1L,
        idSilo = 1L,
        tipo = EstadoSilo.CRITICO,
        mensaje = "Nivel critico",
        fecha = fecha,
        leida = false
    )

    val alerta2 = Alerta(
        id = 2L,
        idSilo = 2L,
        tipo = EstadoSilo.ADVERTENCIA,
        mensaje = "Nivel bajo",
        fecha = fecha.plusHours(1),
        leida = true
    )

    val alerta3 = Alerta(
        id = 3L,
        idSilo = 1L,
        tipo = EstadoSilo.CRITICO,
        mensaje = "Se requiere reposicion",
        fecha = fecha.plusHours(2),
        leida = false
    )

    val alerta4 = Alerta(
        id = 4L,
        idSilo = 3L,
        tipo = EstadoSilo.CRITICO,
        mensaje = "Nivel critico en granja sur",
        fecha = fecha,
        leida = false
    )

    beforeTest {
        dispatcher = StandardTestDispatcher()

        Dispatchers.setMain(dispatcher)

        alertaRepository = mockk()
        siloRepository = mockk()
        granjaRepository = mockk()

        flujoGranjas = MutableStateFlow(
            listOf(granja1, granja2)
        )

        flujoSilos1 = MutableStateFlow(
            listOf(silo1, silo2)
        )

        flujoSilos2 = MutableStateFlow(
            listOf(silo3)
        )

        flujoAlertas1 = MutableStateFlow(
            listOf(alerta1, alerta2, alerta3)
        )

        flujoAlertas2 = MutableStateFlow(
            listOf(alerta4)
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

        every {
            alertaRepository.obtenerAlertasPorGranja(1L)
        } returns flujoAlertas1

        every {
            alertaRepository.obtenerAlertasPorGranja(2L)
        } returns flujoAlertas2

        coEvery {
            granjaRepository.sincronizarGranjas()
        } returns Result.success(Unit)

        coEvery {
            siloRepository.sincronizarSilosPorGranja(any())
        } returns Result.success(Unit)

        coEvery {
            alertaRepository.sincronizarAlertas()
        } returns Result.success(Unit)

        coEvery {
            alertaRepository.marcarLeida(any())
        } returns Result.success(Unit)

        viewModel = AlertaViewModel(
            alertaRepository,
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
            viewModel.granjas.value shouldBe emptyList<Granja>()
            viewModel.detalles.value shouldBe emptyList<AlertaDetalleUi>()
            viewModel.alertas.value shouldBe emptyList<Alerta>()
            viewModel.filtro.value shouldBe FiltroAlertas.TODAS
            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
            viewModel.marcando.value shouldBe emptySet<Long>()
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

    "03 - Debe mantener las alertas vacias sin una granja seleccionada" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            runCurrent()

            viewModel.detalles.value shouldBe
                    emptyList<AlertaDetalleUi>()
        }
    }

    // ==========================================
    // FILTROS Y ORDENAMIENTO
    // ==========================================

    "04 - Debe mostrar todas las alertas" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.size shouldBe 3

            viewModel.detalles.value.map {
                it.alerta.id
            } shouldBe listOf(3L, 2L, 1L)
        }
    }

    "05 - Debe mostrar solamente las alertas pendientes" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)
            viewModel.cambiarFiltro(FiltroAlertas.PENDIENTES)

            runCurrent()

            viewModel.filtro.value shouldBe
                    FiltroAlertas.PENDIENTES

            viewModel.detalles.value.map {
                it.alerta.id
            } shouldBe listOf(3L, 1L)
        }
    }

    "06 - Debe mostrar solamente las alertas leidas" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)
            viewModel.cambiarFiltro(FiltroAlertas.LEIDAS)

            runCurrent()

            viewModel.filtro.value shouldBe FiltroAlertas.LEIDAS

            viewModel.detalles.value.map {
                it.alerta.id
            } shouldBe listOf(2L)
        }
    }

    "07 - Debe recuperar todas las alertas al cambiar el filtro" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)
            viewModel.cambiarFiltro(FiltroAlertas.LEIDAS)

            runCurrent()

            viewModel.detalles.value.size shouldBe 1

            viewModel.cambiarFiltro(FiltroAlertas.TODAS)

            runCurrent()

            viewModel.detalles.value.size shouldBe 3
        }
    }

    "08 - Debe ordenar las alertas desde la mas reciente" {
        runTest(dispatcher) {
            flujoAlertas1.value = listOf(
                alerta2,
                alerta1,
                alerta3
            )

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.map {
                it.alerta
            } shouldBe listOf(alerta3, alerta2, alerta1)
        }
    }

    "09 - Debe ordenar por identificador descendente si las fechas son iguales" {
        runTest(dispatcher) {
            flujoAlertas1.value = listOf(
                alerta1,
                alerta3.copy(fecha = fecha),
                alerta2.copy(fecha = fecha)
            )

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.map {
                it.alerta.id
            } shouldBe listOf(3L, 2L, 1L)
        }
    }

    // ==========================================
    // INFORMACION COMPLEMENTARIA
    // ==========================================

    "10 - Debe asociar correctamente el nombre de granja y codigo de silo" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            val detalle = viewModel.detalles.value.first {
                it.alerta.id == 1L
            }

            detalle.alerta shouldBe alerta1
            detalle.idGranja shouldBe 1L
            detalle.nombreGranja shouldBe "Granja Norte"
            detalle.codigoSilo shouldBe "SILO-001"
        }
    }

    "11 - Debe mostrar un nombre alternativo si no existe la granja" {
        runTest(dispatcher) {
            flujoGranjas.value = emptyList()

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.first()
                .nombreGranja shouldBe "Granja #1"
        }
    }

    "12 - Debe mostrar un nombre alternativo si el nombre de granja esta vacio" {
        runTest(dispatcher) {
            flujoGranjas.value = listOf(
                granja1.copy(nombre = " ")
            )

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.first()
                .nombreGranja shouldBe "Granja #1"
        }
    }

    "13 - Debe mostrar un codigo alternativo si no existe el silo" {
        runTest(dispatcher) {
            flujoSilos1.value = emptyList()

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            val detalle = viewModel.detalles.value.first {
                it.alerta.id == 1L
            }

            detalle.codigoSilo shouldBe "Silo #1"
        }
    }

    "14 - Debe mostrar un codigo alternativo si el codigo del silo esta vacio" {
        runTest(dispatcher) {
            flujoSilos1.value = listOf(
                silo1.copy(codigo = " ")
            )

            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            val detalle = viewModel.detalles.value.first {
                it.alerta.id == 1L
            }

            detalle.codigoSilo shouldBe "Silo #1"
        }
    }

    "15 - Debe conservar la propiedad alertas compatible con los detalles" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.alertas.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.alertas.value shouldBe
                    listOf(alerta3, alerta2, alerta1)

            viewModel.cambiarFiltro(FiltroAlertas.LEIDAS)

            runCurrent()

            viewModel.alertas.value shouldBe listOf(alerta2)
        }
    }

    "16 - Debe actualizar las alertas cuando cambia el flujo local" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.size shouldBe 3

            flujoAlertas1.value = listOf(alerta1)

            runCurrent()

            viewModel.detalles.value.map {
                it.alerta
            } shouldBe listOf(alerta1)
        }
    }

    "17 - Debe mostrar solamente las alertas de la nueva granja" {
        runTest(dispatcher) {
            backgroundScope.launch(
                UnconfinedTestDispatcher(testScheduler)
            ) {
                viewModel.detalles.collect()
            }

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.detalles.value.size shouldBe 3

            viewModel.cargarAlertas(2L)

            runCurrent()

            viewModel.detalles.value.map {
                it.alerta
            } shouldBe listOf(alerta4)

            viewModel.detalles.value.first()
                .nombreGranja shouldBe "Granja Sur"

            flujoAlertas1.value = emptyList()

            runCurrent()

            viewModel.detalles.value.map {
                it.alerta
            } shouldBe listOf(alerta4)
        }
    }

    // ==========================================
    // SINCRONIZACION
    // ==========================================

    "18 - No debe sincronizar identificadores de granja invalidos" {
        runTest(dispatcher) {
            viewModel.cargarAlertas(0L)
            viewModel.cargarAlertas(-1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false

            coVerify(exactly = 0) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 0) {
                siloRepository.sincronizarSilosPorGranja(any())
            }

            coVerify(exactly = 0) {
                alertaRepository.sincronizarAlertas()
            }
        }
    }

    "19 - Debe sincronizar los tres Repository correctamente" {
        runTest(dispatcher) {
            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 1) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            coVerify(exactly = 1) {
                alertaRepository.sincronizarAlertas()
            }
        }
    }

    "20 - Debe activar el estado cargando durante la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarAlertas(1L)

            viewModel.cargando.value shouldBe true

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
        }
    }

    "21 - No debe duplicar una sincronizacion activa de la misma granja" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.cargarAlertas(1L)
            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                alertaRepository.sincronizarAlertas()
            }

            viewModel.cargando.value shouldBe false
        }
    }

    "22 - No debe volver a descargar las granjas si ya fueron sincronizadas" {
        runTest(dispatcher) {
            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                granjaRepository.sincronizarGranjas()
            }

            coVerify(exactly = 2) {
                siloRepository.sincronizarSilosPorGranja(1L)
            }

            coVerify(exactly = 2) {
                alertaRepository.sincronizarAlertas()
            }
        }
    }

    "23 - Debe reintentar sincronizar las granjas si la primera descarga falla" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error granjas")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error granjas"

            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.success(Unit)

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe null

            coVerify(exactly = 2) {
                granjaRepository.sincronizarGranjas()
            }
        }
    }

    // ==========================================
    // ERRORES DE SINCRONIZACION
    // ==========================================

    "24 - Debe mostrar el error de sincronizacion de granjas" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(
                IllegalStateException("Error granjas")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error granjas"
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                alertaRepository.sincronizarAlertas()
            }
        }
    }

    "25 - Debe mostrar el error de sincronizacion de silos" {
        runTest(dispatcher) {
            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(
                IllegalStateException("Error silos")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error silos"
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                alertaRepository.sincronizarAlertas()
            }
        }
    }

    "26 - Debe mostrar el error de sincronizacion de alertas" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } returns Result.failure(
                IllegalStateException("Error alertas")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error alertas"
            viewModel.cargando.value shouldBe false
        }
    }

    "27 - Debe acumular los errores de los tres Repository" {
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

            coEvery {
                alertaRepository.sincronizarAlertas()
            } returns Result.failure(
                IllegalStateException("Error alertas")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "Error granjas\nError silos\nError alertas"

            viewModel.cargando.value shouldBe false
        }
    }

    "28 - Debe utilizar mensajes predeterminados cuando las excepciones no tienen mensaje" {
        runTest(dispatcher) {
            coEvery {
                granjaRepository.sincronizarGranjas()
            } returns Result.failure(IllegalStateException())

            coEvery {
                siloRepository.sincronizarSilosPorGranja(1L)
            } returns Result.failure(IllegalStateException())

            coEvery {
                alertaRepository.sincronizarAlertas()
            } returns Result.failure(IllegalStateException())

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe listOf(
                "No se pudieron actualizar los nombres de las granjas.",
                "No se pudieron actualizar los silos.",
                "No se pudieron actualizar las alertas."
            ).joinToString("\n")
        }
    }

    "29 - Debe manejar una excepcion inesperada durante la carga" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } throws IllegalStateException("Error inesperado")

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo completar la actualización de las alertas."

            viewModel.cargando.value shouldBe false
        }
    }

    "30 - Debe limpiar el mensaje de error" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } returns Result.failure(
                IllegalStateException("Error anterior")
            )

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Error anterior"

            viewModel.limpiarError()

            viewModel.error.value shouldBe null
        }
    }

    // ==========================================
    // CANCELACION DE SINCRONIZACIONES
    // ==========================================

    "31 - Debe finalizar el estado cargando si se cancela la sincronizacion" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.sincronizarAlertas()
            } throws CancellationException("Cancelado")

            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.error.value shouldBe null
        }
    }

    "32 - Debe cancelar la carga anterior cuando cambia la granja" {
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

            viewModel.cargarAlertas(1L)

            runCurrent()

            viewModel.cargarAlertas(2L)

            runCurrent()

            solicitudCancelada shouldBe true
            viewModel.cargando.value shouldBe true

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

    // ==========================================
    // MARCAR ALERTAS COMO LEIDAS
    // ==========================================

    "33 - Debe marcar correctamente una alerta como leida" {
        runTest(dispatcher) {
            viewModel.marcarLeida(1L)

            viewModel.marcando.value shouldBe setOf(1L)

            advanceUntilIdle()

            viewModel.marcando.value shouldBe emptySet<Long>()
            viewModel.error.value shouldBe null

            coVerify(exactly = 1) {
                alertaRepository.marcarLeida(1L)
            }
        }
    }

    "34 - No debe marcar dos veces la misma alerta simultaneamente" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(1L)
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.marcarLeida(1L)
            viewModel.marcarLeida(1L)

            runCurrent()

            viewModel.marcarLeida(1L)

            viewModel.marcando.value shouldBe setOf(1L)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                alertaRepository.marcarLeida(1L)
            }

            viewModel.marcando.value shouldBe emptySet<Long>()
        }
    }

    "35 - Debe permitir marcar alertas diferentes simultaneamente" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(any())
            } coAnswers {
                delay(1000)
                Result.success(Unit)
            }

            viewModel.marcarLeida(1L)
            viewModel.marcarLeida(3L)

            runCurrent()

            viewModel.marcando.value shouldBe setOf(1L, 3L)

            advanceUntilIdle()

            viewModel.marcando.value shouldBe emptySet<Long>()

            coVerify(exactly = 1) {
                alertaRepository.marcarLeida(1L)
            }

            coVerify(exactly = 1) {
                alertaRepository.marcarLeida(3L)
            }
        }
    }

    "36 - Debe mostrar el error al fallar el marcado de una alerta" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(1L)
            } returns Result.failure(
                IllegalStateException("Sin conexion")
            )

            viewModel.marcarLeida(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe "Sin conexion"
            viewModel.marcando.value shouldBe emptySet<Long>()
        }
    }

    "37 - Debe mostrar el mensaje predeterminado si falla el marcado sin mensaje" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(1L)
            } returns Result.failure(
                IllegalStateException()
            )

            viewModel.marcarLeida(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo marcar la alerta como leída."

            viewModel.marcando.value shouldBe emptySet<Long>()
        }
    }

    "38 - Debe manejar una excepcion inesperada al marcar una alerta" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(1L)
            } throws IllegalStateException("Error inesperado")

            viewModel.marcarLeida(1L)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo marcar la alerta como leída."

            viewModel.marcando.value shouldBe emptySet<Long>()
        }
    }

    "39 - Debe limpiar el estado marcando cuando se cancela la operacion" {
        runTest(dispatcher) {
            coEvery {
                alertaRepository.marcarLeida(1L)
            } throws CancellationException("Cancelado")

            viewModel.marcarLeida(1L)

            advanceUntilIdle()

            viewModel.marcando.value shouldBe emptySet<Long>()
            viewModel.error.value shouldBe null
        }
    }

    "40 - No debe mostrar errores de marcado pertenecientes a la granja anterior" {
        runTest(dispatcher) {
            viewModel.cargarAlertas(1L)

            advanceUntilIdle()

            coEvery {
                alertaRepository.marcarLeida(1L)
            } coAnswers {
                delay(1000)
                Result.failure(
                    IllegalStateException("Error granja anterior")
                )
            }

            viewModel.marcarLeida(1L)

            runCurrent()

            viewModel.cargarAlertas(2L)

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.marcando.value shouldBe emptySet<Long>()
            viewModel.cargando.value shouldBe false
        }
    }
})

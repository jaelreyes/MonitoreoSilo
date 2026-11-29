package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.*
import com.example.monitoreosilo.repository.*
import com.example.monitoreosilo.ui.viewmodel.*
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ResumenViewModelTest : StringSpec({
    lateinit var dispatcher: TestDispatcher
    lateinit var vm: ResumenViewModel
    lateinit var silos: SiloRepository
    lateinit var movimientos: MovimientoRepository
    lateinit var granjas: GranjaRepository
    lateinit var disponibles: MutableStateFlow<List<Silo>>
    lateinit var registros: MutableStateFlow<List<Movimiento>>
    val fecha = LocalDateTime.of(2026, 5, 12, 10, 30)
    val norte = Silo(1, 3, "Norte", 100.0, 10.0, EstadoSilo.CRITICO, fecha)
    val este = norte.copy(id = 2, codigo = "Este", nivelActual = 25.0, estadoSilo = EstadoSilo.ADVERTENCIA)

    beforeTest {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        silos = mockk()
        movimientos = mockk()
        granjas = mockk()
        disponibles = MutableStateFlow(listOf(norte, este))
        registros = MutableStateFlow(emptyList())
        every { granjas.obtenerGranjas() } returns flowOf(listOf(Granja(3, "Los \"Pinos\"", "Sur")))
        every { silos.obtenerSilosPorGranja(3) } returns disponibles
        every { movimientos.obtenerMovimientosPorGranja(3) } returns registros
        coEvery { granjas.sincronizarGranjas() } returns Result.success(Unit)
        coEvery { silos.sincronizarSilosPorGranja(any()) } returns Result.success(Unit)
        coEvery { movimientos.sincronizarMovimientos(any()) } returns Result.success(Unit)
        vm = ResumenViewModel(silos, movimientos, granjas)
    }

    fun probar(caso: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        try {
            caso()
        } finally {
            vm.viewModelScope.cancel()
            runCurrent()
        }
    }

    afterTest { Dispatchers.resetMain() }

    "El resumen agrega inventario y movimientos de la selección dentro del intervalo inclusivo" {
        probar {
            backgroundScope.launch { vm.resumen.collect() }
            backgroundScope.launch { vm.granjas.collect() }
            vm.actualizar()
            vm.iniciar(0)
            vm.seleccionarGranja(-1)
            runCurrent()
            vm.idGranjaSeleccionada.value shouldBe null
            vm.resumen.value.totalSilos shouldBe 0
            vm.resumen.value.porcentajeOcupacion shouldBe 0.0
            vm.granjas.value.map { it.id } shouldBe listOf(3L)
            vm.iniciar(3)
            vm.cargando.value shouldBe true
            vm.cargarResumen(3)
            vm.iniciar(4)
            vm.seleccionarGranja(3)
            runCurrent()
            coVerify(exactly = 1) { granjas.sincronizarGranjas() }
            coVerify(exactly = 1) { movimientos.sincronizarMovimientos(1) }
            coVerify(exactly = 1) { movimientos.sincronizarMovimientos(2) }
            val corte = vm.resumen.value.fechaCorte
            val consumo = Movimiento(10, 1, TipoMovimiento.CONSUMO, 3.0, corte.minusDays(7), 8)
            val carga = consumo.copy(id = 11, tipoMovimiento = TipoMovimiento.CARGA, cantidad = 9.0, fecha = corte)
            registros.value = listOf(consumo, carga,
                carga.copy(id = 12, idSilo = 2, tipoMovimiento = TipoMovimiento.DESCARGA, cantidad = 4.0),
                consumo.copy(id = 13, fecha = consumo.fecha.minusNanos(1)),
                carga.copy(id = 14, fecha = corte.plusNanos(1)), carga.copy(id = 15, idSilo = 99))
            runCurrent()
            with(vm.resumen.value) {
                silosDisponibles shouldBe listOf(este, norte)
                totalSilos shouldBe 2
                silosCriticos shouldBe 1
                silosAdvertencia shouldBe 1
                alimentoDisponible shouldBe 35.0
                capacidadTotal shouldBe 200.0
                porcentajeOcupacion shouldBe 17.5
                movimientos7Dias shouldBe 3
                consumo7Dias shouldBe 3.0
                cargas7Dias shouldBe 9.0
                descargas7Dias shouldBe 4.0
            }
            vm.seleccionarSilo(1)
            vm.seleccionarSilo(99)
            runCurrent()
            vm.resumen.value.idSiloSeleccionado shouldBe 1L
            vm.resumen.value.movimientos7Dias shouldBe 2
            vm.resumen.value.estimaciones.keys shouldBe setOf(1L)
            vm.seleccionarSilo(null)
            runCurrent()
            vm.resumen.value.totalSilos shouldBe 2
        }
    }

    "Al actualizar se descarta una selección eliminada y se recalcula la ocupación" {
        probar {
            backgroundScope.launch { vm.resumen.collect() }
            vm.cargarResumen(3)
            runCurrent()
            vm.seleccionarSilo(1)
            runCurrent()
            disponibles.value = listOf(este.copy(nivelActual = 120.0))
            vm.actualizar()
            runCurrent()
            vm.resumen.value.idSiloSeleccionado shouldBe null
            vm.resumen.value.totalSilos shouldBe 1
            vm.resumen.value.porcentajeOcupacion shouldBe 100.0
        }
    }

    "La granja nueva reemplaza la solicitud pendiente y la selección anterior" {
        probar {
            backgroundScope.launch { vm.resumen.collect() }
            vm.cargarResumen(3)
            runCurrent()
            vm.seleccionarSilo(1)
            val cancelada = CompletableDeferred<Unit>()
            coEvery { silos.sincronizarSilosPorGranja(3) } coAnswers {
                try { awaitCancellation() } finally { cancelada.complete(Unit) }
            }
            every { silos.obtenerSilosPorGranja(4) } returns flowOf(emptyList())
            every { movimientos.obtenerMovimientosPorGranja(4) } returns flowOf(emptyList())
            vm.actualizar()
            runCurrent()
            vm.seleccionarGranja(4)
            runCurrent()
            cancelada.isCompleted shouldBe true
            vm.resumen.value.idGranja shouldBe 4L
            vm.resumen.value.idSiloSeleccionado shouldBe null
            vm.resumen.value.silosDisponibles shouldBe emptyList()
            vm.cargando.value shouldBe false
            vm.error.value shouldBe null
        }
    }

    "La sincronización parcial enumera los avisos y conserva el inventario local" {
        probar {
            backgroundScope.launch { vm.resumen.collect() }
            coEvery { granjas.sincronizarGranjas() } returns Result.failure(IOException("Sin conexión"))
            coEvery { silos.sincronizarSilosPorGranja(3) } returns Result.failure(IOException())
            coEvery { movimientos.sincronizarMovimientos(1) } returns Result.failure(IOException())
            vm.cargarResumen(3)
            runCurrent()
            vm.error.value shouldBe "Sin conexión\nNo se pudieron actualizar los silos.\n" +
                "No se pudo actualizar el historial de 1 silo(s). Se utilizan los movimientos guardados."
            vm.resumen.value.totalSilos shouldBe 2
            vm.limpiarError()
            vm.error.value shouldBe null
        }
    }

    "Una excepción interrumpe la sincronización y libera la carga" {
        probar {
            coEvery { granjas.sincronizarGranjas() } throws IOException()
            vm.cargarResumen(3)
            runCurrent()
            vm.error.value shouldBe "No se pudo completar la actualización. Se mantienen los datos guardados."
            vm.cargando.value shouldBe false
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(any()) }
        }
    }

    "El reporte CSV ordena, escapa comillas y permite exportar un solo silo" {
        probar {
            val filas = vm.generarReporteCsv(3).trimEnd().lines()
            filas.size shouldBe 3
            filas.first() shouldBe "id_granja;granja;id_silo;codigo;capacidad_kg;disponible_kg;porcentaje;estado;fecha_actualizacion"
            filas[1] shouldBe "\"3\";\"Los \"\"Pinos\"\"\";\"2\";\"Este\";\"100.0\";\"25.0\";\"25.0\";\"ADVERTENCIA\";\"2026-05-12T10:30\""
            vm.generarReporteCsv(3, 1).trimEnd().lines() shouldBe listOf(filas.first(), filas.last())
            every { granjas.obtenerGranjas() } returns flowOf(emptyList())
            disponibles.value = listOf(norte.copy(capacidadTotal = 0.0))
            vm.generarReporteCsv(3).trimEnd().lines().last() shouldBe
                "\"3\";\"Granja 3\";\"1\";\"Norte\";\"0.0\";\"10.0\";\"0.0\";\"CRITICO\";\"2026-05-12T10:30\""
        }
    }

    "El reporte rechaza una granja inválida o una selección sin datos" {
        probar {
            shouldThrow<IllegalArgumentException> { vm.generarReporteCsv(0) }.message shouldBe
                "Debes seleccionar una granja válida"
            shouldThrow<IllegalStateException> { vm.generarReporteCsv(3, 99) }.message shouldBe
                "No hay datos guardados para la selección"
        }
    }
})

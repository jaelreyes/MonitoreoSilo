package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.*
import com.example.monitoreosilo.repository.*
import com.example.monitoreosilo.ui.viewmodel.*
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
class SiloDetailViewModelTest : StringSpec({
    lateinit var dispatcher: TestDispatcher
    lateinit var vm: SiloDetailViewModel
    lateinit var silos: SiloRepository
    lateinit var movimientos: MovimientoRepository
    lateinit var granjas: GranjaRepository
    lateinit var local: MutableStateFlow<Silo?>
    lateinit var registros: MutableStateFlow<List<Movimiento>>
    val dia = LocalDate.of(2026, 5, 12)
    val silo = Silo(1, 3, "Norte", 100.0, 40.0, EstadoSilo.NORMAL, dia.atStartOfDay())
    fun movimiento(id: Long, tipo: TipoMovimiento, fecha: LocalDate) =
        Movimiento(id, silo.id, tipo, 5.0, fecha.atStartOfDay(), 8)

    beforeTest {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        silos = mockk()
        movimientos = mockk()
        granjas = mockk()
        local = MutableStateFlow(silo)
        registros = MutableStateFlow(emptyList())
        every { silos.obtenerSiloPorId(1) } returns local
        every { movimientos.obtenerMovimientosPorSilo(1) } returns registros
        every { granjas.obtenerGranjas() } returns flowOf(listOf(Granja(3, "Centro", "Sur")))
        coEvery { silos.sincronizarSilosPorGranja(any()) } returns Result.success(Unit)
        coEvery { movimientos.sincronizarMovimientos(any()) } returns Result.success(Unit)
        vm = SiloDetailViewModel(silos, movimientos, granjas)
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

    "El detalle vacío ignora un identificador inválido y observa cambios locales al seleccionar" {
        probar {
            backgroundScope.launch { vm.nombreGranja.collect() }
            backgroundScope.launch { vm.estimacion.collect() }
            backgroundScope.launch { vm.historial.collect() }
            vm.cargarDetalle(0)
            runCurrent()
            vm.silo.value shouldBe null
            vm.nombreGranja.value shouldBe ""
            vm.historial.value shouldBe emptyList()
            vm.cargando.value shouldBe false
            verify(exactly = 0) { silos.obtenerSiloPorId(any()) }

            vm.cargarDetalle(1)
            vm.cargando.value shouldBe true
            runCurrent()
            vm.silo.value shouldBe silo
            vm.nombreGranja.value shouldBe "Centro"
            vm.error.value shouldBe null
            vm.cargando.value shouldBe false
            (vm.ultimaSincronizacion.value != null) shouldBe true

            val hoy = LocalDate.now()
            registros.value = (1L..7L).map { movimiento(it, TipoMovimiento.CONSUMO, hoy.minusDays(it)) }
            runCurrent()
            vm.estimacion.value shouldBe EstimacionConsumo(5.0, 8.0)
            local.value = silo.copy(idGranja = 99)
            runCurrent()
            vm.nombreGranja.value shouldBe "Granja #99"
            local.value = null
            runCurrent()
            vm.estimacion.value shouldBe EstimacionConsumo()
        }
    }

    "El historial incluye los extremos y desempata por id antes de aplicar el filtro de tipo" {
        probar {
            backgroundScope.launch { vm.historial.collect() }
            registros.value = listOf(
                movimiento(1, TipoMovimiento.CARGA, dia),
                movimiento(2, TipoMovimiento.DESCARGA, dia.plusDays(1)),
                movimiento(3, TipoMovimiento.CONSUMO, dia),
                movimiento(4, TipoMovimiento.CARGA, dia.minusDays(1))
            )
            vm.cargarDetalle(1)
            runCurrent()
            vm.historial.value.map { it.id } shouldBe listOf(2L, 3L, 1L, 4L)
            vm.cambiarDesde(dia)
            vm.cambiarHasta(dia.plusDays(1))
            runCurrent()
            vm.historial.value.map { it.id } shouldBe listOf(2L, 3L, 1L)
            vm.cambiarTipo(FiltroTipoHistorial.CARGAS)
            runCurrent()
            vm.historial.value.map { it.id } shouldBe listOf(1L)
            vm.limpiarFiltros()
            runCurrent()
            vm.historial.value shouldBe vm.movimientosSinFiltrar.value.sortedWith(
                compareByDescending<Movimiento> { it.fecha }.thenByDescending { it.id }
            )
        }
    }

    "Un rango invertido conserva el filtro previo y permite corregirlo" {
        probar {
            vm.cambiarHasta(dia)
            vm.cambiarDesde(dia.plusDays(1))
            vm.filtroFechas.value shouldBe FiltroFechasHistorial(hasta = dia)
            vm.errorFiltro.value?.startsWith("Desde") shouldBe true
            vm.cambiarDesde(dia)
            vm.errorFiltro.value shouldBe null
            vm.cambiarHasta(dia.minusDays(1))
            vm.errorFiltro.value?.startsWith("Hasta") shouldBe true
            vm.filtroFechas.value shouldBe FiltroFechasHistorial(dia, dia)
            vm.limpiarFiltroFechas()
            vm.errorFiltro.value shouldBe null
            vm.filtroFechas.value shouldBe FiltroFechasHistorial()
        }
    }

    "Sin silo guardado se informa la acción necesaria antes de sincronizar" {
        probar {
            local.value = null
            vm.cargarDetalle(1)
            runCurrent()
            vm.error.value shouldBe "Primero actualiza el listado de silos de esta granja para guardar sus datos."
            vm.ultimaSincronizacion.value shouldBe null
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(any()) }
            vm.limpiarError()
            vm.error.value shouldBe null
        }
    }

    "Una actualización parcial conserva la última sincronización correcta y reúne los avisos" {
        probar {
            vm.cargarDetalle(1)
            runCurrent()
            val anterior = vm.ultimaSincronizacion.value
            coEvery { silos.sincronizarSilosPorGranja(3) } returns Result.failure(IOException("Sin red"))
            coEvery { movimientos.sincronizarMovimientos(1) } returns Result.failure(IOException())
            vm.cargarDetalle(1)
            runCurrent()
            vm.error.value shouldBe "Sin red\nNo se pudo actualizar el historial. Se muestran los movimientos guardados."
            vm.ultimaSincronizacion.value shouldBe anterior
            vm.cargando.value shouldBe false
        }
    }

    "Una excepción inesperada libera la carga y admite reintento" {
        probar {
            every { silos.obtenerSiloPorId(1) } throws IOException()
            vm.cargarDetalle(1)
            runCurrent()
            vm.error.value shouldBe "No se pudo completar la actualización del detalle."
            vm.cargando.value shouldBe false
            every { silos.obtenerSiloPorId(1) } returns local
            vm.cargarDetalle(1)
            runCurrent()
            vm.error.value shouldBe null
        }
    }

    "Cambiar de silo cancela la carga anterior y una solicitud duplicada se ignora" {
        probar {
            val cancelada = CompletableDeferred<Unit>()
            coEvery { silos.sincronizarSilosPorGranja(3) } coAnswers {
                try { awaitCancellation() } finally { cancelada.complete(Unit) }
            }
            every { silos.obtenerSiloPorId(2) } returns flowOf(silo.copy(id = 2, idGranja = 4))
            vm.cargarDetalle(1)
            runCurrent()
            vm.cargarDetalle(1)
            runCurrent()
            coVerify(exactly = 1) { silos.sincronizarSilosPorGranja(3) }
            vm.cambiarTipo(FiltroTipoHistorial.CONSUMOS)
            vm.cargarDetalle(2)
            runCurrent()
            cancelada.isCompleted shouldBe true
            vm.filtroTipo.value shouldBe FiltroTipoHistorial.TODOS
            vm.error.value shouldBe null
            vm.cargando.value shouldBe false
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(1) }
            coVerify(exactly = 1) { movimientos.sincronizarMovimientos(2) }
        }
    }
})

package com.example.monitoreosilo

import androidx.lifecycle.viewModelScope
import com.example.monitoreosilo.model.*
import com.example.monitoreosilo.repository.*
import com.example.monitoreosilo.ui.viewmodel.*
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.io.IOException
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class MovimientoViewModelTest : StringSpec({
    lateinit var dispatcher: TestDispatcher
    lateinit var vm: MovimientoViewModel
    lateinit var movimientos: MovimientoRepository
    lateinit var silos: SiloRepository
    lateinit var granjas: GranjaRepository
    lateinit var seguimiento: SeguimientoRepository
    lateinit var lista: MutableStateFlow<List<SeguimientoSilo>>
    val fecha = LocalDateTime.of(2026, 5, 12, 10, 30)
    val silo = Silo(1, 3, "Norte", 100.0, 40.0, EstadoSilo.NORMAL, fecha)
    val reposicion = SeguimientoSilo(
        id = 10, idSilo = 1, tipo = "REPOSICION", estado = "PROGRAMADA",
        descripcion = "Pedido de alimento", respuesta = null, idUsuario = 4,
        idResponsable = null, idMovimiento = null, fecha = fecha, fechaActualizacion = fecha,
        fechaProgramada = fecha, cantidadProgramada = 10.3, cantidadRecibida = 0.2
    )

    beforeTest {
        dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        movimientos = mockk()
        silos = mockk()
        granjas = mockk()
        seguimiento = mockk()
        lista = MutableStateFlow(listOf(reposicion))
        every { granjas.obtenerGranjas() } returns flowOf(listOf(Granja(3, "Centro", "Sur")))
        every { silos.obtenerSiloPorId(1) } returns flowOf(silo)
        every { seguimiento.obtener(1) } returns lista
        coEvery { seguimiento.sincronizar(any()) } returns Result.success(Unit)
        coEvery { movimientos.registrarMovimiento(any()) } returns Result.success(Unit)
        coEvery { movimientos.sincronizarMovimientos(any()) } returns Result.success(Unit)
        coEvery { silos.sincronizarSilosPorGranja(any()) } returns Result.success(Unit)
        vm = MovimientoViewModel(movimientos, silos, granjas, seguimiento)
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

    "El formulario conserva la edición al volver y se reinicia al cambiar de usuario" {
        probar {
            vm.formulario.value shouldBe MovimientoFormularioUiState()
            vm.resultado.value shouldBe null
            vm.iniciarFormulario(1, 4, 10)
            vm.formulario.value.idReposicion shouldBe 10L
            vm.cambiarCantidad("8")
            vm.cambiarObservaciones("a".repeat(500))
            vm.formulario.value.errorObservaciones shouldBe null
            vm.cambiarObservaciones("b".repeat(501))
            vm.formulario.value.errorObservaciones shouldBe "Máximo 500 caracteres."
            vm.prepararConfirmacion() shouldBe false
            vm.guardarFormulario()
            runCurrent()
            coVerify(exactly = 0) { movimientos.registrarMovimiento(any()) }
            vm.cambiarObservaciones("a".repeat(500))
            vm.cambiarTipo(TipoMovimiento.CONSUMO)
            vm.elegirReposicion(10)
            vm.iniciarFormulario(1, 4, 10)
            vm.formulario.value shouldBe MovimientoFormularioUiState(1, 4, TipoMovimiento.CONSUMO, "8", "a".repeat(500))
            vm.iniciarFormulario(1, 5)
            vm.formulario.value shouldBe MovimientoFormularioUiState(1, 5)
            runCurrent()
            coVerify(exactly = 1) { seguimiento.sincronizar(1) }
        }
    }

    "El contexto observa la granja y solo las reposiciones programadas" {
        probar {
            backgroundScope.launch { vm.nombreGranja.collect() }
            backgroundScope.launch { vm.reposiciones.collect() }
            runCurrent()
            vm.nombreGranja.value shouldBe ""
            vm.reposiciones.value shouldBe emptyList()
            lista.value = listOf(reposicion, reposicion.copy(id = 11, tipo = "INCIDENCIA"),
                reposicion.copy(id = 12, estado = "COMPLETADA"))
            vm.cargarContexto(1)
            runCurrent()
            vm.silo.value shouldBe silo
            vm.nombreGranja.value shouldBe "Centro"
            vm.reposiciones.value shouldBe listOf(reposicion)
            every { silos.obtenerSiloPorId(2) } returns flowOf(silo.copy(id = 2, idGranja = 8))
            every { seguimiento.obtener(2) } returns flowOf(emptyList())
            vm.cargarContexto(2)
            runCurrent()
            vm.nombreGranja.value shouldBe "Granja #8"
            vm.cargarContexto(0)
            vm.actualizarReposiciones()
            runCurrent()
            vm.silo.value shouldBe null
            vm.reposiciones.value shouldBe emptyList()
            coVerify(exactly = 0) { seguimiento.sincronizar(0) }
        }
    }

    "El estado de errores distingue cantidad vacía, inválida y no positiva" {
        probar {
            backgroundScope.launch { vm.errores.collect() }
            for ((texto, mensaje) in listOf(
                " " to "Ingresa la cantidad.", "abc" to "Ingresa un número válido. Ejemplo: 100,5.",
                "NaN" to "Ingresa un número válido. Ejemplo: 100,5.", "0" to "La cantidad debe ser mayor a cero.",
                "-1" to "La cantidad debe ser mayor a cero."
            )) {
                vm.cambiarCantidad(texto)
                vm.prepararConfirmacion() shouldBe false
                vm.guardarFormulario()
                runCurrent()
                vm.errores.value shouldBe MovimientoErrores(cantidad = mensaje)
            }
            vm.cambiarCantidad(" 10,1 ")
            vm.prepararConfirmacion() shouldBe true
            runCurrent()
            vm.errores.value shouldBe MovimientoErrores()
            coVerify(exactly = 0) { movimientos.registrarMovimiento(any()) }
        }
    }

    "El registro directo requiere cantidad finita positiva y ambos identificadores" {
        probar {
            for (cantidad in listOf(Double.POSITIVE_INFINITY, -1.0)) {
                vm.registrarMovimiento(1, TipoMovimiento.CARGA, cantidad, 4)
                vm.errorCantidad.value shouldBe "La cantidad debe ser un número válido mayor a cero."
            }
            for ((idSilo, idUsuario) in listOf(0L to 4L, 1L to 0L)) {
                vm.registrarMovimiento(idSilo, TipoMovimiento.CARGA, 1.0, idUsuario)
                vm.error.value shouldBe "No se pudo identificar el silo o el usuario."
            }
            runCurrent()
            vm.guardando.value shouldBe false
            coVerify(exactly = 0) { movimientos.registrarMovimiento(any()) }
        }
    }

    "La recepción admite el pendiente exacto y envía una sola solicitud aunque se repita Guardar" {
        probar {
            backgroundScope.launch { vm.reposiciones.collect() }
            vm.iniciarFormulario(1, 4)
            runCurrent()
            vm.elegirReposicion(10)
            vm.cambiarCantidad("10,11")
            vm.prepararConfirmacion() shouldBe false
            vm.guardarFormulario()
            runCurrent()
            vm.errorCantidad.value shouldBe "La cantidad supera los kilos pendientes de esta reposición."
            coVerify(exactly = 0) { movimientos.registrarMovimiento(any()) }
            vm.cambiarCantidad("10,1")
            vm.cambiarObservaciones("Recepción completa")
            vm.prepararConfirmacion() shouldBe true
            val confirmar = CompletableDeferred<Unit>()
            coEvery { movimientos.registrarMovimiento(any()) } coAnswers { confirmar.await(); Result.success(Unit) }
            val antes = vm.formulario.value
            vm.guardarFormulario()
            runCurrent()
            vm.guardando.value shouldBe true
            vm.guardarFormulario()
            vm.registrarMovimiento(1, TipoMovimiento.CARGA, 9.0, 4)
            vm.cambiarCantidad("99")
            vm.cambiarTipo(TipoMovimiento.DESCARGA)
            vm.cambiarObservaciones("Otra")
            vm.elegirReposicion(null)
            vm.actualizarReposiciones()
            vm.formulario.value shouldBe antes
            coVerify(exactly = 1) { seguimiento.sincronizar(1) }
            confirmar.complete(Unit)
            runCurrent()
            val esperado = NuevoMovimientoRequest(1, "CARGA", 10.1, 4, "Recepción completa", 10)
            coVerify(exactly = 1) { movimientos.registrarMovimiento(any()) }
            coVerifyOrder {
                movimientos.registrarMovimiento(esperado)
                movimientos.sincronizarMovimientos(1)
                seguimiento.sincronizar(1)
                silos.sincronizarSilosPorGranja(3)
            }
            vm.resultado.value shouldBe true
            vm.guardando.value shouldBe false
            vm.resetearResultado()
            vm.resultado.value shouldBe null
        }
    }

    "Una reposición ajena, agotada o sin cantidad válida impide la recepción" {
        probar {
            backgroundScope.launch { vm.reposiciones.collect() }
            vm.iniciarFormulario(1, 4, 10)
            vm.cambiarCantidad("1")
            for (invalida in listOf(reposicion.copy(idSilo = 2), reposicion.copy(cantidadRecibida = 10.3),
                reposicion.copy(cantidadProgramada = null))) {
                lista.value = listOf(invalida)
                runCurrent()
                vm.prepararConfirmacion() shouldBe false
                vm.error.value shouldBe "Esta reposición ya no está disponible para recibir alimento. Actualiza la lista."
                vm.guardarFormulario()
            }
            runCurrent()
            coVerify(exactly = 0) { movimientos.registrarMovimiento(any()) }
        }
    }

    "Un rechazo del repositorio conserva el mensaje y evita el refresco" {
        probar {
            coEvery { movimientos.registrarMovimiento(any()) } returns Result.failure(IOException("Sin red"))
            vm.registrarDesdeFormulario(1, TipoMovimiento.DESCARGA, "3", 4)
            runCurrent()
            vm.error.value shouldBe "Sin red"
            vm.guardando.value shouldBe false
            vm.resultado.value shouldBe null
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(any()) }
        }
    }

    "Una excepción durante el envío advierte revisar el historial antes del reintento" {
        probar {
            coEvery { movimientos.registrarMovimiento(any()) } throws IOException()
            vm.registrarMovimiento(1, TipoMovimiento.CONSUMO, 2.0, 4)
            runCurrent()
            vm.error.value shouldBe "No se pudo completar la solicitud. Revisa el historial antes de intentar nuevamente."
            vm.guardando.value shouldBe false
            vm.resultado.value shouldBe null
        }
    }

    "Un refresco fallido tras la confirmación conserva el guardado exitoso" {
        probar {
            coEvery { movimientos.sincronizarMovimientos(1) } throws IOException()
            vm.registrarMovimiento(1, TipoMovimiento.CONSUMO, 2.0, 4)
            runCurrent()
            vm.resultado.value shouldBe true
            vm.error.value shouldBe null
            coVerify(exactly = 1) { movimientos.registrarMovimiento(NuevoMovimientoRequest(1, "CONSUMO", 2.0, 4)) }
        }
    }

    "La sincronización de reposiciones ignora duplicados y permite reintentar después de un fallo" {
        probar {
            val respuesta = CompletableDeferred<Result<Unit>>()
            coEvery { seguimiento.sincronizar(1) } coAnswers { respuesta.await() }
            vm.cargarContexto(1)
            vm.actualizarReposiciones()
            runCurrent()
            vm.actualizandoReposiciones.value shouldBe true
            coVerify(exactly = 1) { seguimiento.sincronizar(1) }
            respuesta.complete(Result.failure(IOException()))
            runCurrent()
            vm.actualizandoReposiciones.value shouldBe false
            vm.error.value shouldBe "No se pudieron actualizar las reposiciones. Comprueba la conexión y vuelve a intentar."
            coEvery { seguimiento.sincronizar(1) } returns Result.success(Unit)
            vm.actualizarReposiciones()
            runCurrent()
            vm.error.value shouldBe null
        }
    }

    "Cancelar durante el registro libera el formulario y evita publicar un éxito" {
        probar {
            coEvery { movimientos.registrarMovimiento(any()) } coAnswers { awaitCancellation() }
            vm.registrarMovimiento(1, TipoMovimiento.CARGA, 2.0, 4)
            runCurrent()
            vm.guardando.value shouldBe true
            vm.viewModelScope.cancel()
            runCurrent()
            vm.guardando.value shouldBe false
            vm.resultado.value shouldBe null
            vm.error.value shouldBe null
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(any()) }
        }
    }

    "Cambiar de silo sincroniza B mientras la solicitud de A sigue pendiente" {
        probar {
            val respuestaA = CompletableDeferred<Result<Unit>>()
            val respuestaB = CompletableDeferred<Result<Unit>>()
            val canceladaA = CompletableDeferred<Unit>()
            coEvery { seguimiento.sincronizar(1) } coAnswers {
                try {
                    respuestaA.await()
                } catch (e: CancellationException) {
                    canceladaA.complete(Unit)
                    throw e
                }
            }
            coEvery { seguimiento.sincronizar(2) } coAnswers { respuestaB.await() }

            vm.cargarContexto(1)
            runCurrent()
            coVerify(exactly = 1) { seguimiento.sincronizar(1) }
            vm.actualizandoReposiciones.value shouldBe true

            vm.cargarContexto(2)
            runCurrent()
            coVerify(exactly = 1) { seguimiento.sincronizar(2) }
            canceladaA.isCompleted shouldBe true
            vm.actualizandoReposiciones.value shouldBe true
            vm.error.value shouldBe null

            vm.cargarContexto(2)
            vm.actualizarReposiciones()
            runCurrent()
            coVerify(exactly = 1) { seguimiento.sincronizar(2) }
            respuestaB.complete(Result.failure(IOException()))
            runCurrent()
            vm.actualizandoReposiciones.value shouldBe false
            vm.error.value shouldBe "No se pudieron actualizar las reposiciones. Comprueba la conexión y vuelve a intentar."
        }
    }

    "Volver a A conserva la carga y el estado de la solicitud nueva ante una respuesta tardía" {
        probar {
            val liberarPrimera = CompletableDeferred<Unit>()
            val segundaA = CompletableDeferred<Result<Unit>>()
            var llamadasA = 0
            coEvery { seguimiento.sincronizar(1) } coAnswers {
                if (++llamadasA == 1) {
                    try {
                        awaitCancellation()
                    } catch (e: CancellationException) {
                        // Simula un origen que todavía entrega un resultado al ser cancelado.
                        withContext(NonCancellable) { liberarPrimera.await() }
                        Result.failure(IOException("Respuesta obsoleta"))
                    }
                } else segundaA.await()
            }
            coEvery { seguimiento.sincronizar(2) } coAnswers { awaitCancellation() }
            try {
                for (id in listOf(1L, 2L, 3L, 1L)) {
                    vm.cargarContexto(id)
                    runCurrent()
                }
                coVerifySequence {
                    seguimiento.sincronizar(1)
                    seguimiento.sincronizar(2)
                    seguimiento.sincronizar(3)
                    seguimiento.sincronizar(1)
                }
                liberarPrimera.complete(Unit)
                runCurrent()
                vm.actualizandoReposiciones.value shouldBe true
                vm.error.value shouldBe null
                segundaA.complete(Result.success(Unit))
                runCurrent()
                vm.actualizandoReposiciones.value shouldBe false
                vm.error.value shouldBe null
            } finally {
                liberarPrimera.complete(Unit)
            }
        }
    }

    "Quitar la selección cancela el refresco y permite seleccionar el silo nuevamente" {
        probar {
            val cancelada = CompletableDeferred<Unit>()
            coEvery { seguimiento.sincronizar(1) } coAnswers {
                try { awaitCancellation() } finally { cancelada.complete(Unit) }
            }
            vm.cargarContexto(1)
            runCurrent()
            vm.cargarContexto(0)
            vm.actualizarReposiciones()
            runCurrent()
            cancelada.isCompleted shouldBe true
            vm.actualizandoReposiciones.value shouldBe false
            coVerify(exactly = 0) { seguimiento.sincronizar(0) }
            coEvery { seguimiento.sincronizar(1) } returns Result.success(Unit)
            vm.cargarContexto(1)
            runCurrent()
            coVerify(exactly = 2) { seguimiento.sincronizar(1) }
            vm.error.value shouldBe null
        }
    }

    "Cambiar de formulario durante el registro conserva el refresco de A y atiende la última selección" {
        probar {
            val confirmar = CompletableDeferred<Result<Unit>>()
            val respuestaC = CompletableDeferred<Result<Unit>>()
            coEvery { movimientos.registrarMovimiento(any()) } coAnswers { confirmar.await() }
            coEvery { seguimiento.sincronizar(3) } coAnswers { respuestaC.await() }
            vm.iniciarFormulario(1, 4)
            runCurrent()
            vm.cambiarCantidad("8")
            vm.guardarFormulario()
            runCurrent()
            vm.iniciarFormulario(2, 4)
            vm.iniciarFormulario(3, 4)
            vm.actualizarReposiciones()
            runCurrent()
            vm.guardando.value shouldBe true
            coVerify(exactly = 0) { seguimiento.sincronizar(3) }

            confirmar.complete(Result.success(Unit))
            runCurrent()
            vm.guardando.value shouldBe false
            vm.actualizandoReposiciones.value shouldBe true
            vm.resultado.value shouldBe null
            vm.error.value shouldBe null
            vm.formulario.value.idSilo shouldBe 3L
            coVerifyOrder {
                movimientos.registrarMovimiento(NuevoMovimientoRequest(1, "CARGA", 8.0, 4))
                movimientos.sincronizarMovimientos(1)
                seguimiento.sincronizar(1)
                silos.sincronizarSilosPorGranja(3)
                seguimiento.sincronizar(3)
            }
            coVerify(exactly = 0) { seguimiento.sincronizar(2) }
            coVerify(exactly = 1) { seguimiento.sincronizar(3) }
            respuestaC.complete(Result.success(Unit))
            runCurrent()
            vm.actualizandoReposiciones.value shouldBe false
        }
    }

    "Un rechazo del guardado anterior no publica errores en el nuevo formulario" {
        probar {
            val respuesta = CompletableDeferred<Result<Unit>>()
            coEvery { movimientos.registrarMovimiento(any()) } coAnswers { respuesta.await() }
            coEvery { seguimiento.sincronizar(2) } coAnswers { awaitCancellation() }
            vm.iniciarFormulario(1, 4)
            runCurrent()
            vm.registrarMovimiento(1, TipoMovimiento.CARGA, 8.0, 4)
            runCurrent()
            vm.iniciarFormulario(2, 4)
            respuesta.complete(Result.failure(IOException("Error del silo anterior")))
            runCurrent()
            vm.guardando.value shouldBe false
            vm.actualizandoReposiciones.value shouldBe true
            vm.error.value shouldBe null
            vm.resultado.value shouldBe null
            coVerify(exactly = 1) { seguimiento.sincronizar(2) }
            coVerify(exactly = 0) { movimientos.sincronizarMovimientos(any()) }
        }
    }
})


package com.example.monitoreosilo

import android.util.Log
import com.example.monitoreosilo.data.MovimientoDao
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.model.TipoMovimiento
import com.example.monitoreosilo.network.MovimientoDto
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.repository.MovimientoRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException
import java.time.LocalDateTime

class MovimientoRepositoryTest : StringSpec({

    lateinit var movimientoDao: MovimientoDao
    lateinit var apiService: SiloApiService
    lateinit var repository: MovimientoRepository

    val movimientoDto = MovimientoDto(
        id = 1L,
        idSilo = 10L,
        tipoMovimiento = "CARGA",
        cantidad = 200.0,
        fecha = "2026-10-20T10:00:00",
        idUsuario = 5L,
        nivelAnterior = 300.0,
        nivelPosterior = 500.0,
        observaciones = "Carga de alimento",
        idReposicion = null
    )

    val movimiento = Movimiento(
        id = 1L,
        idSilo = 10L,
        tipoMovimiento = TipoMovimiento.CARGA,
        cantidad = 200.0,
        fecha = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        idUsuario = 5L,
        nivelAnterior = 300.0,
        nivelPosterior = 500.0,
        observaciones = "Carga de alimento",
        idReposicion = null
    )

    val request = NuevoMovimientoRequest(
        idSilo = 10L,
        tipoMovimiento = "CARGA",
        cantidad = 200.0,
        idUsuario = 5L,
        observaciones = "Carga de alimento"
    )

    beforeTest {
        movimientoDao = mockk()
        apiService = mockk()

        repository = MovimientoRepository(
            movimientoDao,
            apiService
        )

        mockkStatic(Log::class)

        every {
            Log.e(any<String>(), any<String>(), any<Throwable>())
        } returns 0
    }

    afterTest {
        unmockkStatic(Log::class)
    }

    // CONSULTAS LOCALES

    "Debe obtener los movimientos guardados por silo" {
        runTest {
            every {
                movimientoDao.obtenerMovimientosPorSilo(10L)
            } returns flowOf(listOf(movimiento))

            val resultado =
                repository.obtenerMovimientosPorSilo(10L).first()

            resultado shouldBe listOf(movimiento)
        }
    }

    "Debe obtener los movimientos guardados por granja" {
        runTest {
            every {
                movimientoDao.obtenerMovimientosPorGranja(2L)
            } returns flowOf(listOf(movimiento))

            val resultado =
                repository.obtenerMovimientosPorGranja(2L).first()

            resultado shouldBe listOf(movimiento)
        }
    }

    "Debe devolver una lista vacia cuando no existen movimientos" {
        runTest {
            every {
                movimientoDao.obtenerMovimientosPorSilo(10L)
            } returns flowOf(emptyList())

            val resultado =
                repository.obtenerMovimientosPorSilo(10L).first()

            resultado.isEmpty() shouldBe true
        }
    }

    // REGISTRO DE MOVIMIENTOS

    "Debe registrar correctamente una carga de alimento" {
        runTest {
            coEvery {
                apiService.registrarMovimiento(request)
            } returns Response.success(201, movimientoDto)

            val resultado =
                repository.registrarMovimiento(request)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.registrarMovimiento(request)
            }
        }
    }

    "Debe enviar correctamente una descarga de alimento" {
        runTest {
            val descarga = request.copy(
                tipoMovimiento = "DESCARGA"
            )

            coEvery {
                apiService.registrarMovimiento(descarga)
            } returns Response.success(
                movimientoDto.copy(
                    tipoMovimiento = "DESCARGA"
                )
            )

            val resultado =
                repository.registrarMovimiento(descarga)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.registrarMovimiento(descarga)
            }
        }
    }

    "Debe enviar correctamente un consumo de alimento" {
        runTest {
            val consumo = request.copy(
                tipoMovimiento = "CONSUMO"
            )

            coEvery {
                apiService.registrarMovimiento(consumo)
            } returns Response.success(
                movimientoDto.copy(
                    tipoMovimiento = "CONSUMO"
                )
            )

            val resultado =
                repository.registrarMovimiento(consumo)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.registrarMovimiento(consumo)
            }
        }
    }

    "Debe devolver un error cuando el servidor rechaza el registro" {
        runTest {
            coEvery {
                apiService.registrarMovimiento(request)
            } returns Response.error(
                400,
                "".toResponseBody()
            )

            val resultado =
                repository.registrarMovimiento(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo guardar el movimiento (400)"
        }
    }

    "Debe informar un problema de conexion al registrar" {
        runTest {
            coEvery {
                apiService.registrarMovimiento(request)
            } throws IOException("Sin conexion")

            val resultado =
                repository.registrarMovimiento(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Revisa tu conexión."
        }
    }

    "Debe devolver una excepcion inesperada durante el registro" {
        runTest {
            coEvery {
                apiService.registrarMovimiento(request)
            } throws IllegalStateException("Error inesperado")

            val resultado =
                repository.registrarMovimiento(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación de movimientos."
        }
    }

    "Debe respetar la cancelacion al registrar un movimiento" {
        runTest {
            coEvery {
                apiService.registrarMovimiento(request)
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.registrarMovimiento(request)
            }
        }
    }

    // SINCRONIZACION DEL HISTORIAL

    "Debe sincronizar y guardar los movimientos correctamente" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(movimientoDto)
            )

            coEvery {
                movimientoDao.insertarMovimientos(
                    listOf(movimiento)
                )
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(
                    listOf(movimiento)
                )
            }
        }
    }

    "Debe sincronizar correctamente un historial vacio" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(emptyList())

            coEvery {
                movimientoDao.insertarMovimientos(emptyList())
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(emptyList())
            }
        }
    }

    "Debe devolver un error cuando el historial no tiene cuerpo" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success<List<MovimientoDto>>(null)

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los movimientos"

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe devolver un error HTTP al sincronizar el historial" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo actualizar el historial (500)"

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    // VALIDACION DE NIVELES

    "Debe rechazar un nivel anterior negativo" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(nivelAnterior = -10.0)
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor devolvió un nivel anterior inválido."

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe rechazar un nivel posterior negativo" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(nivelPosterior = -10.0)
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor devolvió un nivel posterior inválido."

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe rechazar un nivel anterior no finito" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(
                        nivelAnterior = Double.NaN
                    )
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor devolvió un nivel anterior inválido."

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe rechazar un nivel posterior infinito" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(
                        nivelPosterior = Double.POSITIVE_INFINITY
                    )
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor devolvió un nivel posterior inválido."

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe permitir niveles anterior y posterior nulos" {
        runTest {
            val dto = movimientoDto.copy(
                nivelAnterior = null,
                nivelPosterior = null
            )

            val entidad = movimiento.copy(
                nivelAnterior = null,
                nivelPosterior = null
            )

            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(listOf(dto))

            coEvery {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            }
        }
    }

    "Debe permitir niveles iguales a cero" {
        runTest {
            val dto = movimientoDto.copy(
                nivelAnterior = 0.0,
                nivelPosterior = 0.0
            )

            val entidad = movimiento.copy(
                nivelAnterior = 0.0,
                nivelPosterior = 0.0
            )

            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(listOf(dto))

            coEvery {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            }
        }
    }

    // CONVERSION DE DATOS

    "Debe convertir correctamente los tres tipos de movimiento" {
        runTest {
            val datos = TipoMovimiento.entries.map { tipo ->
                movimientoDto.copy(
                    id = tipo.ordinal.toLong() + 1L,
                    tipoMovimiento = tipo.name
                )
            }

            val entidades = TipoMovimiento.entries.map { tipo ->
                movimiento.copy(
                    id = tipo.ordinal.toLong() + 1L,
                    tipoMovimiento = tipo
                )
            }

            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(datos)

            coEvery {
                movimientoDao.insertarMovimientos(entidades)
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(entidades)
            }
        }
    }

    "Debe conservar el identificador de reposicion" {
        runTest {
            val dto = movimientoDto.copy(
                idReposicion = 20L
            )

            val entidad = movimiento.copy(
                idReposicion = 20L
            )

            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(listOf(dto))

            coEvery {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            } returns Unit

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                movimientoDao.insertarMovimientos(
                    listOf(entidad)
                )
            }
        }
    }

    "Debe rechazar un tipo de movimiento desconocido" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(
                        tipoMovimiento = "INVALIDO"
                    )
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe rechazar una fecha con formato invalido" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(
                    movimientoDto.copy(fecha = "fecha-invalida")
                )
            )

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    // MANEJO DE ERRORES

    "Debe informar un problema de conexion al sincronizar" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } throws IOException("Sin conexion")

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Revisa tu conexión."

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }

    "Debe devolver un error cuando falla el almacenamiento local" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } returns Response.success(
                listOf(movimientoDto)
            )

            coEvery {
                movimientoDao.insertarMovimientos(any())
            } throws IllegalStateException("Error de almacenamiento")

            val resultado =
                repository.sincronizarMovimientos(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación de movimientos."
        }
    }

    "Debe respetar la cancelacion al sincronizar movimientos" {
        runTest {
            coEvery {
                apiService.obtenerMovimientosPorSilo(10L)
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarMovimientos(10L)
            }

            coVerify(exactly = 0) {
                movimientoDao.insertarMovimientos(any())
            }
        }
    }
})

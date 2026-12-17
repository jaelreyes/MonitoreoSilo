
package com.example.monitoreosilo

import com.example.monitoreosilo.data.SeguimientoDao
import com.example.monitoreosilo.model.SeguimientoSilo
import com.example.monitoreosilo.network.CerrarSeguimientoRequest
import com.example.monitoreosilo.network.NuevoSeguimientoRequest
import com.example.monitoreosilo.network.SeguimientoDto
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.repository.SeguimientoRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException
import java.time.LocalDateTime

class SeguimientoRepositoryTest : StringSpec({

    lateinit var dao: SeguimientoDao
    lateinit var api: SiloApiService
    lateinit var repository: SeguimientoRepository

    val seguimientoDto = SeguimientoDto(
        id = 1L,
        idSilo = 10L,
        tipo = "REPOSICION",
        estado = "PENDIENTE",
        descripcion = "Programar reposicion de alimento",
        respuesta = null,
        idUsuario = 5L,
        idResponsable = 6L,
        idMovimiento = null,
        fecha = "2026-10-20T10:00:00",
        fechaActualizacion = "2026-10-20T10:30:00",
        fechaProgramada = "2026-10-22T09:00:00",
        cantidadProgramada = 500.0,
        cantidadRecibida = 100.0
    )

    val seguimiento = SeguimientoSilo(
        id = 1L,
        idSilo = 10L,
        tipo = "REPOSICION",
        estado = "PENDIENTE",
        descripcion = "Programar reposicion de alimento",
        respuesta = null,
        idUsuario = 5L,
        idResponsable = 6L,
        idMovimiento = null,
        fecha = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        fechaActualizacion = LocalDateTime.parse(
            "2026-10-20T10:30:00"
        ),
        fechaProgramada = LocalDateTime.parse(
            "2026-10-22T09:00:00"
        ),
        cantidadProgramada = 500.0,
        cantidadRecibida = 100.0
    )

    val request = NuevoSeguimientoRequest(
        idSilo = 10L,
        tipo = "REPOSICION",
        descripcion = "Programar reposicion de alimento",
        fechaProgramada = "2026-10-22T09:00:00",
        cantidadProgramada = 500.0
    )

    beforeTest {
        dao = mockk()
        api = mockk()

        repository = SeguimientoRepository(
            dao,
            api
        )
    }

    // CONSULTAS LOCALES

    "Debe obtener los seguimientos guardados por silo" {
        runTest {
            every {
                dao.obtenerPorSilo(10L)
            } returns flowOf(listOf(seguimiento))

            val resultado =
                repository.obtener(10L).first()

            resultado shouldBe listOf(seguimiento)
        }
    }

    "Debe devolver una lista vacia cuando no existen seguimientos" {
        runTest {
            every {
                dao.obtenerPorSilo(10L)
            } returns flowOf(emptyList())

            val resultado =
                repository.obtener(10L).first()

            resultado.isEmpty() shouldBe true
        }
    }

    // SINCRONIZACION

    "Debe sincronizar y guardar correctamente los seguimientos" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(seguimientoDto)
            )

            coEvery {
                dao.insertar(listOf(seguimiento))
            } returns Unit

            val resultado =
                repository.sincronizar(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.insertar(listOf(seguimiento))
            }
        }
    }

    "Debe sincronizar correctamente una lista vacia" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(emptyList())

            coEvery {
                dao.insertar(emptyList())
            } returns Unit

            val resultado =
                repository.sincronizar(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.insertar(emptyList())
            }
        }
    }

    "Debe sincronizar varios seguimientos del mismo silo" {
        runTest {
            val segundoDto = seguimientoDto.copy(
                id = 2L,
                descripcion = "Segundo seguimiento"
            )

            val segundaEntidad = seguimiento.copy(
                id = 2L,
                descripcion = "Segundo seguimiento"
            )

            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(seguimientoDto, segundoDto)
            )

            coEvery {
                dao.insertar(
                    listOf(seguimiento, segundaEntidad)
                )
            } returns Unit

            val resultado =
                repository.sincronizar(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.insertar(
                    listOf(seguimiento, segundaEntidad)
                )
            }
        }
    }

    "Debe informar un error HTTP al sincronizar" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación (500)."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar cuando el servidor no devuelve seguimientos" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success<List<SeguimientoDto>>(null)

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los datos."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    // CREACION DE SEGUIMIENTOS

    "Debe crear y guardar correctamente un seguimiento" {
        runTest {
            coEvery {
                api.crearSeguimiento(request)
            } returns Response.success(
                201,
                seguimientoDto
            )

            coEvery {
                dao.insertar(listOf(seguimiento))
            } returns Unit

            val resultado =
                repository.crear(request)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                api.crearSeguimiento(request)
            }

            coVerify(exactly = 1) {
                dao.insertar(listOf(seguimiento))
            }
        }
    }

    "Debe informar cuando el servidor rechaza la creacion" {
        runTest {
            coEvery {
                api.crearSeguimiento(request)
            } returns Response.error(
                400,
                "".toResponseBody()
            )

            val resultado =
                repository.crear(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación (400)."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar cuando la creacion no devuelve datos" {
        runTest {
            coEvery {
                api.crearSeguimiento(request)
            } returns Response.success<SeguimientoDto>(null)

            val resultado =
                repository.crear(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los datos."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    // CIERRE DE SEGUIMIENTOS

    "Debe cerrar y actualizar correctamente un seguimiento" {
        runTest {
            val respuesta = "Reposicion completada"

            val dtoCerrado = seguimientoDto.copy(
                estado = "CERRADO",
                respuesta = respuesta,
                cantidadRecibida = 500.0
            )

            val entidadCerrada = seguimiento.copy(
                estado = "CERRADO",
                respuesta = respuesta,
                cantidadRecibida = 500.0
            )

            coEvery {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            } returns Response.success(dtoCerrado)

            coEvery {
                dao.insertar(listOf(entidadCerrada))
            } returns Unit

            val resultado =
                repository.cerrar(1L, respuesta)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            }

            coVerify(exactly = 1) {
                dao.insertar(listOf(entidadCerrada))
            }
        }
    }

    "Debe informar cuando el servidor rechaza el cierre" {
        runTest {
            val respuesta = "Reposicion completada"

            coEvery {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            } returns Response.error(
                403,
                "".toResponseBody()
            )

            val resultado =
                repository.cerrar(1L, respuesta)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación (403)."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar cuando el cierre no devuelve datos" {
        runTest {
            val respuesta = "Reposicion completada"

            coEvery {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            } returns Response.success<SeguimientoDto>(null)

            val resultado =
                repository.cerrar(1L, respuesta)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los datos."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    // CONVERSION DE DATOS

    "Debe permitir campos opcionales nulos" {
        runTest {
            val dto = seguimientoDto.copy(
                respuesta = null,
                idResponsable = null,
                idMovimiento = null,
                fechaProgramada = null,
                cantidadProgramada = null,
                cantidadRecibida = null
            )

            val entidad = seguimiento.copy(
                respuesta = null,
                idResponsable = null,
                idMovimiento = null,
                fechaProgramada = null,
                cantidadProgramada = null,
                cantidadRecibida = null
            )

            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(listOf(dto))

            coEvery {
                dao.insertar(listOf(entidad))
            } returns Unit

            val resultado =
                repository.sincronizar(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.insertar(listOf(entidad))
            }
        }
    }

    "Debe conservar el identificador del movimiento relacionado" {
        runTest {
            val dto = seguimientoDto.copy(
                idMovimiento = 25L
            )

            val entidad = seguimiento.copy(
                idMovimiento = 25L
            )

            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(listOf(dto))

            coEvery {
                dao.insertar(listOf(entidad))
            } returns Unit

            val resultado =
                repository.sincronizar(10L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.insertar(listOf(entidad))
            }
        }
    }

    "Debe rechazar una fecha de creacion invalida" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(
                    seguimientoDto.copy(
                        fecha = "fecha-invalida"
                    )
                )
            )

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe rechazar una fecha de actualizacion invalida" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(
                    seguimientoDto.copy(
                        fechaActualizacion = "fecha-invalida"
                    )
                )
            )

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe rechazar una fecha programada invalida" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(
                    seguimientoDto.copy(
                        fechaProgramada = "fecha-invalida"
                    )
                )
            )

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    // MANEJO DE ERRORES

    "Debe informar un problema de conexion al sincronizar" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } throws IOException("Sin conexion")

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Los cambios requieren conexión."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar un problema de conexion al crear" {
        runTest {
            coEvery {
                api.crearSeguimiento(request)
            } throws IOException("Sin conexion")

            val resultado =
                repository.crear(request)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Los cambios requieren conexión."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar un problema de conexion al cerrar" {
        runTest {
            val respuesta = "Reposicion completada"

            coEvery {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            } throws IOException("Sin conexion")

            val resultado =
                repository.cerrar(1L, respuesta)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Los cambios requieren conexión."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe devolver una excepcion inesperada del servidor" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } throws IllegalStateException("Error inesperado")

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación de seguimientos."

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe informar cuando falla el almacenamiento local" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } returns Response.success(
                listOf(seguimientoDto)
            )

            coEvery {
                dao.insertar(any())
            } throws IllegalStateException(
                "Error de almacenamiento"
            )

            val resultado =
                repository.sincronizar(10L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo completar la operación de seguimientos."
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe respetar la cancelacion al sincronizar" {
        runTest {
            coEvery {
                api.obtenerSeguimientos(10L)
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizar(10L)
            }

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe respetar la cancelacion al crear" {
        runTest {
            coEvery {
                api.crearSeguimiento(request)
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.crear(request)
            }

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }

    "Debe respetar la cancelacion al cerrar" {
        runTest {
            val respuesta = "Reposicion completada"

            coEvery {
                api.cerrarSeguimiento(
                    1L,
                    CerrarSeguimientoRequest(respuesta)
                )
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.cerrar(1L, respuesta)
            }

            coVerify(exactly = 0) {
                dao.insertar(any())
            }
        }
    }
})


package com.example.monitoreosilo

import com.example.monitoreosilo.data.AlertaDao
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.network.AlertaDto
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.repository.AlertaRepository
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response
import java.io.IOException
import java.time.LocalDateTime

class AlertaRepositoryTest : StringSpec({
    "La lectura de alertas utiliza la ruta PUT del controlador Spring" {
        val metodo = SiloApiService::class.java.declaredMethods.single { it.name == "marcarAlertaLeida" }
        metodo.getAnnotation(retrofit2.http.PUT::class.java)!!.value shouldBe "alertas/{id}/marcar-leida"
        metodo.parameterAnnotations.first().filterIsInstance<retrofit2.http.Path>().single().value shouldBe "id"
    }

    lateinit var alertaDao: AlertaDao
    lateinit var apiService: SiloApiService
    lateinit var repository: AlertaRepository

    val alertaDto = AlertaDto(
        id = 1L,
        idSilo = 10L,
        tipo = "CRITICO",
        mensaje = "Nivel critico de alimento",
        fecha = "2026-10-20T10:00:00",
        leida = false
    )

    val alerta = Alerta(
        id = 1L,
        idSilo = 10L,
        tipo = EstadoSilo.CRITICO,
        mensaje = "Nivel critico de alimento",
        fecha = LocalDateTime.parse(
            "2026-10-20T10:00:00"
        ),
        leida = false
    )

    val segundaAlertaDto = AlertaDto(
        id = 2L,
        idSilo = 20L,
        tipo = "ADVERTENCIA",
        mensaje = "Nivel bajo de alimento",
        fecha = "2026-10-20T11:00:00",
        leida = true
    )

    val segundaAlerta = Alerta(
        id = 2L,
        idSilo = 20L,
        tipo = EstadoSilo.ADVERTENCIA,
        mensaje = "Nivel bajo de alimento",
        fecha = LocalDateTime.parse(
            "2026-10-20T11:00:00"
        ),
        leida = true
    )

    beforeTest {
        alertaDao = mockk()
        apiService = mockk()

        repository = AlertaRepository(
            alertaDao,
            apiService
        )
    }

    // CONSULTAS LOCALES

    "Debe obtener las alertas guardadas por granja" {
        runTest {
            every {
                alertaDao.obtenerAlertasPorGranja(1L)
            } returns flowOf(
                listOf(alerta, segundaAlerta)
            )

            val resultado =
                repository.obtenerAlertasPorGranja(1L).first()

            resultado shouldBe listOf(
                alerta,
                segundaAlerta
            )

            verify(exactly = 1) {
                alertaDao.obtenerAlertasPorGranja(1L)
            }

            coVerify(exactly = 0) {
                apiService.obtenerAlertas()
            }
        }
    }

    "Debe devolver una lista vacia cuando la granja no tiene alertas" {
        runTest {
            every {
                alertaDao.obtenerAlertasPorGranja(1L)
            } returns flowOf(emptyList())

            val resultado =
                repository.obtenerAlertasPorGranja(1L).first()

            resultado.isEmpty() shouldBe true
        }
    }

    "Debe obtener las alertas no leidas" {
        runTest {
            every {
                alertaDao.obtenerAlertasNoLeidas()
            } returns flowOf(listOf(alerta))

            val resultado =
                repository.obtenerAlertasNoLeidas().first()

            resultado shouldBe listOf(alerta)

            verify(exactly = 1) {
                alertaDao.obtenerAlertasNoLeidas()
            }
        }
    }

    "Debe devolver una lista vacia cuando no existen alertas no leidas" {
        runTest {
            every {
                alertaDao.obtenerAlertasNoLeidas()
            } returns flowOf(emptyList())

            val resultado =
                repository.obtenerAlertasNoLeidas().first()

            resultado.isEmpty() shouldBe true
        }
    }

    // SINCRONIZACION DE ALERTAS

    "Debe sincronizar y guardar correctamente una alerta" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(alertaDto)
            )

            coEvery {
                alertaDao.insertarAlertas(
                    listOf(alerta)
                )
            } returns Unit

            val resultado =
                repository.sincronizarAlertas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.obtenerAlertas()
            }

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(
                    listOf(alerta)
                )
            }
        }
    }

    "Debe sincronizar varias alertas conservando sus datos" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(alertaDto, segundaAlertaDto)
            )

            coEvery {
                alertaDao.insertarAlertas(
                    listOf(alerta, segundaAlerta)
                )
            } returns Unit

            val resultado =
                repository.sincronizarAlertas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(
                    listOf(alerta, segundaAlerta)
                )
            }
        }
    }

    "Debe sincronizar correctamente una lista vacia" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(emptyList())

            coEvery {
                alertaDao.insertarAlertas(emptyList())
            } returns Unit

            val resultado =
                repository.sincronizarAlertas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(emptyList())
            }
        }
    }

    "Debe informar cuando falla la sincronizacion con error HTTP" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar las alertas (500)"

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe informar cuando el servidor no devuelve las alertas" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success<List<AlertaDto>>(null)

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió las alertas"

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    // MARCAR ALERTAS COMO LEIDAS

    "Debe marcar una alerta como leida y guardar su actualizacion" {
        runTest {
            val dtoLeida = alertaDto.copy(
                leida = true
            )

            val entidadLeida = alerta.copy(
                leida = true
            )

            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.success(dtoLeida)

            coEvery {
                alertaDao.insertarAlerta(entidadLeida)
            } returns 1L

            val resultado =
                repository.marcarLeida(1L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.marcarAlertaLeida(1L)
            }

            coVerify(exactly = 1) {
                alertaDao.insertarAlerta(entidadLeida)
            }
        }
    }

    "Debe conservar el estado de lectura devuelto por el servidor" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.success(alertaDto)

            coEvery {
                alertaDao.insertarAlerta(alerta)
            } returns 1L

            val resultado =
                repository.marcarLeida(1L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                alertaDao.insertarAlerta(alerta)
            }
        }
    }

    "Debe informar cuando el servidor rechaza marcar una alerta como leida" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.error(
                403,
                "".toResponseBody()
            )

            val resultado =
                repository.marcarLeida(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo marcar la alerta como leída (403)"

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    "Debe informar cuando la alerta no existe en el servidor" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(99L)
            } returns Response.error(
                404,
                "".toResponseBody()
            )

            val resultado =
                repository.marcarLeida(99L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo marcar la alerta como leída (404)"

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    "Debe informar cuando el servidor no devuelve la alerta actualizada" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.success<AlertaDto>(null)

            val resultado =
                repository.marcarLeida(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió la alerta actualizada"

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    // CONVERSION Y VALIDACION DE DATOS

    "Debe convertir correctamente una alerta de tipo NORMAL" {
        runTest {
            val dtoNormal = alertaDto.copy(
                tipo = "NORMAL"
            )

            val entidadNormal = alerta.copy(
                tipo = EstadoSilo.NORMAL
            )

            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(dtoNormal)
            )

            coEvery {
                alertaDao.insertarAlertas(
                    listOf(entidadNormal)
                )
            } returns Unit

            val resultado =
                repository.sincronizarAlertas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(
                    listOf(entidadNormal)
                )
            }
        }
    }

    "Debe rechazar un tipo de alerta desconocido" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(
                    alertaDto.copy(
                        tipo = "DESCONOCIDO"
                    )
                )
            )

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            (
                    resultado.exceptionOrNull()
                            is IllegalArgumentException
                    ) shouldBe true

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe rechazar una fecha de alerta invalida" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(
                    alertaDto.copy(
                        fecha = "fecha-invalida"
                    )
                )
            )

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "No debe guardar parcialmente una lista que contiene una alerta invalida" {
        runTest {
            val dtoInvalido = segundaAlertaDto.copy(
                tipo = "INVALIDO"
            )

            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(alertaDto, dtoInvalido)
            )

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe rechazar una alerta actualizada con fecha invalida" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.success(
                alertaDto.copy(
                    leida = true,
                    fecha = "fecha-invalida"
                )
            )

            val resultado =
                repository.marcarLeida(1L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    // MANEJO DE ERRORES

    "Debe informar un problema de conexion al sincronizar" {
        runTest {
            val excepcion = IOException("Sin conexion")

            coEvery {
                apiService.obtenerAlertas()
            } throws excepcion

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Puedes consultar las alertas guardadas."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe informar un problema de conexion al marcar una alerta como leida" {
        runTest {
            val excepcion = IOException("Sin conexion")

            coEvery {
                apiService.marcarAlertaLeida(1L)
            } throws excepcion

            val resultado =
                repository.marcarLeida(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Puedes consultar las alertas guardadas."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    "Debe devolver una excepcion inesperada del servidor" {
        runTest {
            val excepcion =
                IllegalStateException("Error inesperado")

            coEvery {
                apiService.obtenerAlertas()
            } throws excepcion

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull() shouldBe
                    excepcion

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe informar cuando falla el almacenamiento local de alertas" {
        runTest {
            val excepcion =
                IllegalStateException("Error de almacenamiento")

            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(alertaDto)
            )

            coEvery {
                alertaDao.insertarAlertas(any())
            } throws excepcion

            val resultado =
                repository.sincronizarAlertas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull() shouldBe
                    excepcion

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(
                    listOf(alerta)
                )
            }
        }
    }

    "Debe informar cuando falla el almacenamiento de una alerta leida" {
        runTest {
            val excepcion =
                IllegalStateException("Error de almacenamiento")

            val dtoLeida = alertaDto.copy(
                leida = true
            )

            val entidadLeida = alerta.copy(
                leida = true
            )

            coEvery {
                apiService.marcarAlertaLeida(1L)
            } returns Response.success(dtoLeida)

            coEvery {
                alertaDao.insertarAlerta(entidadLeida)
            } throws excepcion

            val resultado =
                repository.marcarLeida(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull() shouldBe
                    excepcion
        }
    }

    // DISPONIBILIDAD DE DATOS LOCALES

    "Debe permitir consultar alertas guardadas despues de un fallo de conexion" {
        runTest {
            every {
                alertaDao.obtenerAlertasPorGranja(1L)
            } returns flowOf(
                listOf(alerta, segundaAlerta)
            )

            coEvery {
                apiService.obtenerAlertas()
            } throws IOException("Sin conexion")

            val sincronizacion =
                repository.sincronizarAlertas()

            sincronizacion.isFailure shouldBe true

            val alertasGuardadas =
                repository.obtenerAlertasPorGranja(1L).first()

            alertasGuardadas shouldBe listOf(
                alerta,
                segundaAlerta
            )

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe respetar la cancelacion al sincronizar alertas" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarAlertas()
            }

            coVerify(exactly = 0) {
                alertaDao.insertarAlertas(any())
            }
        }
    }

    "Debe respetar la cancelacion al marcar una alerta como leida" {
        runTest {
            coEvery {
                apiService.marcarAlertaLeida(1L)
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.marcarLeida(1L)
            }

            coVerify(exactly = 0) {
                alertaDao.insertarAlerta(any())
            }
        }
    }

    "Debe respetar la cancelacion durante el almacenamiento local" {
        runTest {
            coEvery {
                apiService.obtenerAlertas()
            } returns Response.success(
                listOf(alertaDto)
            )

            coEvery {
                alertaDao.insertarAlertas(any())
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarAlertas()
            }

            coVerify(exactly = 1) {
                alertaDao.insertarAlertas(
                    listOf(alerta)
                )
            }
        }
    }
})

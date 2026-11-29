
package com.example.monitoreosilo

import com.example.monitoreosilo.data.GranjaDao
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.network.GranjaDto
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.repository.GranjaRepository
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

class GranjaRepositoryTest : StringSpec({

    lateinit var granjaDao: GranjaDao
    lateinit var apiService: SiloApiService
    lateinit var repository: GranjaRepository

    val granjaDto = GranjaDto(
        id = 1L,
        nombre = "Granja Melipilla",
        ubicacion = "Melipilla"
    )

    val granja = Granja(
        id = 1L,
        nombre = "Granja Melipilla",
        ubicacion = "Melipilla"
    )

    val segundaGranjaDto = GranjaDto(
        id = 2L,
        nombre = "Granja San Pedro",
        ubicacion = "San Pedro"
    )

    val segundaGranja = Granja(
        id = 2L,
        nombre = "Granja San Pedro",
        ubicacion = "San Pedro"
    )

    beforeTest {
        granjaDao = mockk()
        apiService = mockk()

        repository = GranjaRepository(
            granjaDao,
            apiService
        )
    }

    // CONSULTAS LOCALES

    "Debe obtener las granjas guardadas localmente" {
        runTest {
            every {
                granjaDao.obtenerGranjas()
            } returns flowOf(listOf(granja))

            val resultado =
                repository.obtenerGranjas().first()

            resultado shouldBe listOf(granja)

            verify(exactly = 1) {
                granjaDao.obtenerGranjas()
            }

            coVerify(exactly = 0) {
                apiService.obtenerGranjas()
            }
        }
    }

    "Debe devolver una lista vacia cuando no existen granjas" {
        runTest {
            every {
                granjaDao.obtenerGranjas()
            } returns flowOf(emptyList())

            val resultado =
                repository.obtenerGranjas().first()

            resultado.isEmpty() shouldBe true
        }
    }

    "Debe obtener varias granjas guardadas localmente" {
        runTest {
            val granjas = listOf(
                granja,
                segundaGranja
            )

            every {
                granjaDao.obtenerGranjas()
            } returns flowOf(granjas)

            val resultado =
                repository.obtenerGranjas().first()

            resultado shouldBe granjas
        }
    }

    // SINCRONIZACION DE GRANJAS

    "Debe sincronizar y guardar correctamente una granja" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success(
                listOf(granjaDto)
            )

            coEvery {
                granjaDao.insertarGranjas(
                    listOf(granja)
                )
            } returns Unit

            val resultado =
                repository.sincronizarGranjas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.obtenerGranjas()
            }

            coVerify(exactly = 1) {
                granjaDao.insertarGranjas(
                    listOf(granja)
                )
            }
        }
    }

    "Debe sincronizar correctamente varias granjas" {
        runTest {
            val datos = listOf(
                granjaDto,
                segundaGranjaDto
            )

            val entidades = listOf(
                granja,
                segundaGranja
            )

            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success(datos)

            coEvery {
                granjaDao.insertarGranjas(entidades)
            } returns Unit

            val resultado =
                repository.sincronizarGranjas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                granjaDao.insertarGranjas(entidades)
            }
        }
    }

    "Debe sincronizar correctamente una lista vacia" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success(emptyList())

            coEvery {
                granjaDao.insertarGranjas(emptyList())
            } returns Unit

            val resultado =
                repository.sincronizarGranjas()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                granjaDao.insertarGranjas(emptyList())
            }
        }
    }

    // ERRORES HTTP

    "Debe informar cuando el servidor devuelve un error 500" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar las granjas (500)"

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    "Debe informar cuando el servidor devuelve un error 401" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.error(
                401,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar las granjas (401)"

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    "Debe informar cuando el servidor no devuelve las granjas" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success<List<GranjaDto>>(null)

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió las granjas"

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    // MANEJO DE ERRORES

    "Debe informar cuando no existe conexion con el servidor" {
        runTest {
            val excepcion = IOException("Sin conexion")

            coEvery {
                apiService.obtenerGranjas()
            } throws excepcion

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Puedes consultar las granjas guardadas."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    "Debe informar cuando ocurre una excepcion inesperada" {
        runTest {
            val excepcion =
                IllegalStateException("Error inesperado")

            coEvery {
                apiService.obtenerGranjas()
            } throws excepcion

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron guardar los datos de las granjas."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    "Debe informar cuando falla el almacenamiento local" {
        runTest {
            val excepcion =
                IllegalStateException("Error de almacenamiento")

            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success(
                listOf(granjaDto)
            )

            coEvery {
                granjaDao.insertarGranjas(any())
            } throws excepcion

            val resultado =
                repository.sincronizarGranjas()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron guardar los datos de las granjas."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 1) {
                granjaDao.insertarGranjas(
                    listOf(granja)
                )
            }
        }
    }

    // DISPONIBILIDAD DE DATOS LOCALES

    "Debe permitir consultar las granjas guardadas despues de un fallo de conexion" {
        runTest {
            every {
                granjaDao.obtenerGranjas()
            } returns flowOf(
                listOf(granja, segundaGranja)
            )

            coEvery {
                apiService.obtenerGranjas()
            } throws IOException("Sin conexion")

            val sincronizacion =
                repository.sincronizarGranjas()

            sincronizacion.isFailure shouldBe true

            val granjasGuardadas =
                repository.obtenerGranjas().first()

            granjasGuardadas shouldBe listOf(
                granja,
                segundaGranja
            )

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe respetar la cancelacion durante la consulta al servidor" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarGranjas()
            }

            coVerify(exactly = 0) {
                granjaDao.insertarGranjas(any())
            }
        }
    }

    "Debe respetar la cancelacion durante el almacenamiento local" {
        runTest {
            coEvery {
                apiService.obtenerGranjas()
            } returns Response.success(
                listOf(granjaDto)
            )

            coEvery {
                granjaDao.insertarGranjas(any())
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarGranjas()
            }

            coVerify(exactly = 1) {
                granjaDao.insertarGranjas(
                    listOf(granja)
                )
            }
        }
    }
})

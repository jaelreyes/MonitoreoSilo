package com.example.monitoreosilo

import com.example.monitoreosilo.data.SiloDao
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.network.ActualizarSiloRequest
import com.example.monitoreosilo.network.NuevoSiloRequest
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.network.SiloDto
import com.example.monitoreosilo.repository.SiloRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow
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

class SiloRepositoryTest : StringSpec({

    val siloDto = SiloDto(
        id = 1L,
        idGranja = 1L,
        codigo = "SILO-TEST",
        capacidadTotal = 1000.0,
        nivelActual = 500.0,
        estadoSilo = "NORMAL",
        fechaActualizacion = "2026-10-20T10:00:00",
        tipoAlimento = "Maiz"
    )

    val silo = Silo(
        id = 1L,
        idGranja = 1L,
        codigo = "SILO-TEST",
        capacidadTotal = 1000.0,
        nivelActual = 500.0,
        estadoSilo = EstadoSilo.NORMAL,
        fechaActualizacion =
            LocalDateTime.parse("2026-10-20T10:00:00"),
        tipoAlimento = "Maiz"
    )

    val nuevoSilo = NuevoSiloRequest(
        idGranja = 1L,
        codigo = "SILO-TEST",
        tipoAlimento = "Maiz",
        capacidadTotal = 1000.0,
        nivelActual = 500.0
    )

    val actualizarSilo = ActualizarSiloRequest(
        codigo = "SILO-EDITADO",
        tipoAlimento = "Trigo",
        capacidadTotal = 1500.0
    )

    "Auditoria alta y edicion confirmadas sobreviven a un fallo posterior de lectura" {
        val api = mockk<SiloApiService>()
        val repo = SiloRepository(mockk(relaxed = true), api)
        coEvery { api.crearSilo(nuevoSilo) } returns Response.success(siloDto)
        coEvery { api.actualizarSilo(1, actualizarSilo) } returns Response.success(siloDto)
        coEvery { api.obtenerSilosPorGranja(1) } throws IOException("red de prueba")
        val alta = repo.crearSilo(nuevoSilo)
        val edicion = repo.actualizarSilo(1, 1, actualizarSilo)
        listOf(alta.isSuccess, edicion.isSuccess) shouldBe listOf(true, true)
    }

    "Auditoria errores de escritura no filtran detalles de excepciones" {
        val api = mockk<SiloApiService>()
        val repo = SiloRepository(mockk(relaxed = true), api)
        coEvery { api.crearSilo(nuevoSilo) } throws IOException("detalle interno")
        coEvery { api.actualizarSilo(1, actualizarSilo) } throws IllegalArgumentException("detalle interno")
        coEvery { api.eliminarSilo(1) } throws IllegalStateException("detalle interno")
        val resultados = listOf(repo.crearSilo(nuevoSilo), repo.actualizarSilo(1,1,actualizarSilo), repo.eliminarSilo(1))
        resultados.map { it.exceptionOrNull()?.message?.contains("detalle interno") } shouldBe listOf(false,false,false)
    }

    // CONSULTAS LOCALES

    "Obtener un silo por su ID desde Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            every {
                dao.obtenerSiloPorId(1L)
            } returns flowOf(silo)

            val repository = SiloRepository(dao, api)

            repository.obtenerSiloPorId(1L)
                .first() shouldBe silo
        }
    }

    "Obtener los silos de una granja desde Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            every {
                dao.obtenerSilosPorGranja(1L)
            } returns flowOf(listOf(silo))

            val repository = SiloRepository(dao, api)

            repository.obtenerSilosPorGranja(1L)
                .first() shouldBe listOf(silo)
        }
    }

    "Obtener los silos criticos desde Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            val siloCritico = silo.copy(
                nivelActual = 0.0,
                estadoSilo = EstadoSilo.CRITICO
            )

            every {
                dao.obtenerSilosCriticos()
            } returns flowOf(listOf(siloCritico))

            val repository = SiloRepository(dao, api)

            repository.obtenerSilosCriticos()
                .first() shouldBe listOf(siloCritico)
        }
    }

    // SINCRONIZACION

    "Sincronizar silos guarda los datos en Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(listOf(siloDto))

            coEvery {
                dao.reconciliar(1L, any())
            } returns Unit

            val repository = SiloRepository(dao, api)

            val resultado =
                repository.sincronizarSilosPorGranja(1L)

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.reconciliar(1L, listOf(silo))
            }
        }
    }

    "Una respuesta HTTP fallida conserva los datos locales" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado =
                repository.sincronizarSilosPorGranja(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar los silos (500). " +
                    "Se mantienen los datos guardados."

            coVerify(exactly = 0) {
                dao.reconciliar(1L, any())
            }
        }
    }

    "Una respuesta sin datos genera un error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success<List<SiloDto>>(null)

            val repository = SiloRepository(dao, api)

            val resultado =
                repository.sincronizarSilosPorGranja(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los silos."
        }
    }

    "Una capacidad invalida impide guardar los silos" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(
                listOf(siloDto.copy(capacidadTotal = 0.0))
            )

            val repository = SiloRepository(dao, api)

            val resultado =
                repository.sincronizarSilosPorGranja(1L)

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.reconciliar(1L, any())
            }
        }
    }

    "Un nivel negativo impide guardar los silos" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(
                listOf(siloDto.copy(nivelActual = -10.0))
            )

            val repository = SiloRepository(dao, api)

            repository.sincronizarSilosPorGranja(1L)
                .isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.reconciliar(1L, any())
            }
        }
    }

    "Un nivel superior a la capacidad genera un error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(
                listOf(siloDto.copy(nivelActual = 2000.0))
            )

            val repository = SiloRepository(dao, api)

            repository.sincronizarSilosPorGranja(1L)
                .isFailure shouldBe true

            coVerify(exactly = 0) {
                dao.reconciliar(1L, any())
            }
        }
    }

    "Un error de conexion conserva los datos guardados" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } throws IOException("Sin conexion")

            val repository = SiloRepository(dao, api)

            val resultado =
                repository.sincronizarSilosPorGranja(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. " +
                    "Se muestran los datos guardados en el teléfono."

            coVerify(exactly = 0) {
                dao.reconciliar(1L, any())
            }
        }
    }

    // CREAR SILO

    "Crear un silo sincroniza los datos de la granja" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.crearSilo(nuevoSilo)
            } returns Response.success(201, siloDto)

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(listOf(siloDto))

            coEvery {
                dao.reconciliar(1L, any())
            } returns Unit

            val repository = SiloRepository(dao, api)

            repository.crearSilo(nuevoSilo)
                .isSuccess shouldBe true

            coVerify(exactly = 1) {
                api.crearSilo(nuevoSilo)
            }

            coVerify(exactly = 1) {
                dao.reconciliar(1L, listOf(silo))
            }
        }
    }

    "Un error al crear el silo genera un resultado fallido" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.crearSilo(nuevoSilo)
            } returns Response.error(
                400,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.crearSilo(nuevoSilo)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo crear el silo (400)."

            coVerify(exactly = 0) {
                api.obtenerSilosPorGranja(any())
            }
        }
    }

    "Una excepcion al crear un silo genera un error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.crearSilo(nuevoSilo)
            } throws IOException("Sin conexion")

            val repository = SiloRepository(dao, api)

            val resultado = repository.crearSilo(nuevoSilo)

            resultado.isFailure shouldBe true
            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo conectar con el servidor."
        }
    }

    // ACTUALIZAR SILO

    "Actualizar un silo sincroniza los datos de Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            val dtoEditado = siloDto.copy(
                codigo = "SILO-EDITADO",
                tipoAlimento = "Trigo",
                capacidadTotal = 1500.0
            )

            val siloEditado = silo.copy(
                codigo = "SILO-EDITADO",
                tipoAlimento = "Trigo",
                capacidadTotal = 1500.0
            )

            coEvery {
                api.actualizarSilo(1L, actualizarSilo)
            } returns Response.success(dtoEditado)

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } returns Response.success(listOf(dtoEditado))

            coEvery {
                dao.reconciliar(1L, any())
            } returns Unit

            val repository = SiloRepository(dao, api)

            repository.actualizarSilo(
                1L,
                1L,
                actualizarSilo
            ).isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.reconciliar(1L, listOf(siloEditado))
            }
        }
    }

    "Un error al actualizar el silo genera un resultado fallido" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.actualizarSilo(1L, actualizarSilo)
            } returns Response.error(
                400,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.actualizarSilo(
                1L,
                1L,
                actualizarSilo
            )

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo actualizar el silo (400)."

            coVerify(exactly = 0) {
                api.obtenerSilosPorGranja(any())
            }
        }
    }

    "Una excepcion al actualizar un silo genera un error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.actualizarSilo(1L, actualizarSilo)
            } throws IOException("Sin conexion")

            val repository = SiloRepository(dao, api)

            val resultado = repository.actualizarSilo(
                1L,
                1L,
                actualizarSilo
            )

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo conectar con el servidor."
        }
    }

    // ELIMINAR SILO

    "Eliminar un silo correctamente lo elimina de Room" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.success<Unit>(204, null)

            coEvery {
                dao.eliminarSiloPorId(1L)
            } returns Unit

            val repository = SiloRepository(dao, api)

            repository.eliminarSilo(1L)
                .isSuccess shouldBe true

            coVerify(exactly = 1) {
                dao.eliminarSiloPorId(1L)
            }
        }
    }

    "Eliminar un silo con sesion invalida devuelve error 401" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.error(
                401,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "Tu sesión no es válida. Inicia sesión nuevamente."

            coVerify(exactly = 0) {
                dao.eliminarSiloPorId(any())
            }
        }
    }

    "Eliminar un silo sin permisos devuelve error 403" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.error(
                403,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No tienes permisos para eliminar silos."

            coVerify(exactly = 0) {
                dao.eliminarSiloPorId(any())
            }
        }
    }

    "Eliminar un silo inexistente devuelve error 404" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.error(
                404,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El silo ya no existe en el servidor."

            coVerify(exactly = 0) {
                dao.eliminarSiloPorId(any())
            }
        }
    }

    "Eliminar un silo con registros relacionados devuelve error 409" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.error(
                409,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se puede eliminar el silo porque tiene registros relacionados."

            coVerify(exactly = 0) {
                dao.eliminarSiloPorId(any())
            }
        }
    }

    "Eliminar un silo con error del servidor devuelve error 500" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo eliminar el silo (500)."
        }
    }

    "Eliminar un silo sin conexion genera un mensaje de error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } throws IOException("Sin conexion")

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo conectar con el servidor."
        }
    }

    "Una excepcion inesperada al eliminar genera un error" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.eliminarSilo(1L)
            } throws IllegalStateException("Error inesperado")

            val repository = SiloRepository(dao, api)

            val resultado = repository.eliminarSilo(1L)

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo confirmar la eliminación. Actualiza la lista."
        }
    }

    // CANCELACION DE CORRUTINAS

    "Cancelar una sincronizacion propaga la cancelacion" {

        runTest {

            val dao = mockk<SiloDao>()
            val api = mockk<SiloApiService>()

            coEvery {
                api.obtenerSilosPorGranja(1L)
            } throws CancellationException("Cancelado")

            val repository = SiloRepository(dao, api)

            shouldThrow<CancellationException> {
                repository.sincronizarSilosPorGranja(1L)
            }
        }
    }
})

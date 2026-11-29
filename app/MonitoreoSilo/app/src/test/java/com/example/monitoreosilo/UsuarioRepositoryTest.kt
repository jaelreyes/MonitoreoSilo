
package com.example.monitoreosilo

import com.example.monitoreosilo.data.UsuarioDao
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.model.Usuario
import com.example.monitoreosilo.network.SiloApiService
import com.example.monitoreosilo.network.UsuarioDto
import com.example.monitoreosilo.repository.UsuarioRepository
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

class UsuarioRepositoryTest : StringSpec({

    lateinit var usuarioDao: UsuarioDao
    lateinit var apiService: SiloApiService
    lateinit var repository: UsuarioRepository

    val operarioDto = UsuarioDto(
        id = 1L,
        rut = "11111111-1",
        nombre = "Usuario Operario",
        rol = "OPERARIO",
        idGranja = 10L
    )

    val operario = Usuario(
        id = 1L,
        rut = "11111111-1",
        nombre = "Usuario Operario",
        rol = RolUsuario.OPERARIO,
        idGranja = 10L
    )

    val supervisorDto = UsuarioDto(
        id = 2L,
        rut = "22222222-2",
        nombre = "Usuario Supervisor",
        rol = "SUPERVISOR",
        idGranja = 20L
    )

    val supervisor = Usuario(
        id = 2L,
        rut = "22222222-2",
        nombre = "Usuario Supervisor",
        rol = RolUsuario.SUPERVISOR,
        idGranja = 20L
    )

    val jefaturaDto = UsuarioDto(
        id = 3L,
        rut = "33333333-3",
        nombre = "Usuario Jefatura",
        rol = "JEFATURA",
        idGranja = 30L
    )

    val jefatura = Usuario(
        id = 3L,
        rut = "33333333-3",
        nombre = "Usuario Jefatura",
        rol = RolUsuario.JEFATURA,
        idGranja = 30L
    )

    beforeTest {
        usuarioDao = mockk()
        apiService = mockk()

        repository = UsuarioRepository(
            usuarioDao,
            apiService
        )
    }

    // CONSULTAS LOCALES

    "Debe obtener los usuarios guardados localmente" {
        runTest {
            val usuarios = listOf(
                operario,
                supervisor,
                jefatura
            )

            every {
                usuarioDao.obtenerUsuarios()
            } returns flowOf(usuarios)

            repository.obtenerUsuarios().first() shouldBe
                    usuarios

            verify(exactly = 1) {
                usuarioDao.obtenerUsuarios()
            }

            coVerify(exactly = 0) {
                apiService.obtenerUsuarios()
            }
        }
    }

    "Debe devolver una lista vacia cuando no existen usuarios" {
        runTest {
            every {
                usuarioDao.obtenerUsuarios()
            } returns flowOf(emptyList())

            repository.obtenerUsuarios()
                .first()
                .isEmpty() shouldBe true
        }
    }

    // SINCRONIZACION DE USUARIOS

    "Debe sincronizar correctamente un usuario operario" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(operarioDto)
            )

            coEvery {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                apiService.obtenerUsuarios()
            }

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            }
        }
    }

    "Debe sincronizar correctamente un usuario supervisor" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(supervisorDto)
            )

            coEvery {
                usuarioDao.insertarUsuarios(
                    listOf(supervisor)
                )
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(supervisor)
                )
            }
        }
    }

    "Debe sincronizar correctamente un usuario jefatura" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(jefaturaDto)
            )

            coEvery {
                usuarioDao.insertarUsuarios(
                    listOf(jefatura)
                )
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(jefatura)
                )
            }
        }
    }

    "Debe sincronizar varios usuarios conservando sus roles y granjas" {
        runTest {
            val datos = listOf(
                operarioDto,
                supervisorDto,
                jefaturaDto
            )

            val entidades = listOf(
                operario,
                supervisor,
                jefatura
            )

            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(datos)

            coEvery {
                usuarioDao.insertarUsuarios(entidades)
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(entidades)
            }
        }
    }

    "Debe sincronizar correctamente una lista vacia" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(emptyList())

            coEvery {
                usuarioDao.insertarUsuarios(emptyList())
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(emptyList())
            }
        }
    }

    "Debe informar cuando el servidor no devuelve los usuarios" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success<List<UsuarioDto>>(null)

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "El servidor no devolvió los usuarios"

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe convertir el usuario sin incluir el token en la entidad local" {
        runTest {
            val dtoConToken = operarioDto.copy(
                token = "token-ficticio-de-prueba"
            )

            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(dtoConToken)
            )

            coEvery {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            } returns Unit

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isSuccess shouldBe true

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            }
        }
    }

    // ERRORES HTTP

    "Debe informar cuando el servidor devuelve error 401" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.error(
                401,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar los usuarios (401)"

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe informar cuando el servidor devuelve error 403" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.error(
                403,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar los usuarios (403)"

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe informar cuando el servidor devuelve error 500" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.error(
                500,
                "".toResponseBody()
            )

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron actualizar los usuarios (500)"

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    // VALIDACION DE DATOS

    "Debe rechazar un usuario con un rol desconocido" {
        runTest {
            val dtoInvalido = operarioDto.copy(
                rol = "DESCONOCIDO"
            )

            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(dtoInvalido)
            )

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron procesar o guardar los datos de los usuarios."

            (
                    resultado.exceptionOrNull()?.cause
                            is IllegalArgumentException
                    ) shouldBe true

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "No debe guardar parcialmente una lista con un rol invalido" {
        runTest {
            val dtoInvalido = supervisorDto.copy(
                rol = "INVALIDO"
            )

            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(operarioDto, dtoInvalido)
            )

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    // MANEJO DE EXCEPCIONES

    "Debe informar cuando no existe conexion con el servidor" {
        runTest {
            val excepcion = IOException("Sin conexion")

            coEvery {
                apiService.obtenerUsuarios()
            } throws excepcion

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudo contactar al servidor. Puedes consultar los usuarios guardados."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe informar cuando ocurre una excepcion inesperada" {
        runTest {
            val excepcion =
                IllegalStateException("Error inesperado")

            coEvery {
                apiService.obtenerUsuarios()
            } throws excepcion

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron procesar o guardar los datos de los usuarios."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe informar cuando falla el almacenamiento local" {
        runTest {
            val excepcion =
                IllegalStateException("Error de almacenamiento")

            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(operarioDto)
            )

            coEvery {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            } throws excepcion

            val resultado =
                repository.sincronizarUsuarios()

            resultado.isFailure shouldBe true

            resultado.exceptionOrNull()?.message shouldBe
                    "No se pudieron procesar o guardar los datos de los usuarios."

            resultado.exceptionOrNull()?.cause shouldBe
                    excepcion

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            }
        }
    }

    // DISPONIBILIDAD DE DATOS LOCALES

    "Debe permitir consultar usuarios guardados despues de un fallo de conexion" {
        runTest {
            val usuarios = listOf(
                operario,
                supervisor,
                jefatura
            )

            every {
                usuarioDao.obtenerUsuarios()
            } returns flowOf(usuarios)

            coEvery {
                apiService.obtenerUsuarios()
            } throws IOException("Sin conexion")

            val sincronizacion =
                repository.sincronizarUsuarios()

            sincronizacion.isFailure shouldBe true

            repository.obtenerUsuarios().first() shouldBe
                    usuarios

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    // CANCELACION DE CORRUTINAS

    "Debe respetar la cancelacion durante la consulta al servidor" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarUsuarios()
            }

            coVerify(exactly = 0) {
                usuarioDao.insertarUsuarios(any())
            }
        }
    }

    "Debe respetar la cancelacion durante el almacenamiento local" {
        runTest {
            coEvery {
                apiService.obtenerUsuarios()
            } returns Response.success(
                listOf(operarioDto)
            )

            coEvery {
                usuarioDao.insertarUsuarios(any())
            } throws CancellationException("Cancelado")

            shouldThrow<CancellationException> {
                repository.sincronizarUsuarios()
            }

            coVerify(exactly = 1) {
                usuarioDao.insertarUsuarios(
                    listOf(operario)
                )
            }
        }
    }
})

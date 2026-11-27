package com.example.monitoreosilo

import com.example.monitoreosilo.network.ClimaApiService
import com.example.monitoreosilo.network.ClimaActualDto
import com.example.monitoreosilo.network.ClimaDto
import com.example.monitoreosilo.repository.ClimaRepository
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.assertions.throwables.shouldThrow
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import java.io.IOException

class ClimaRepositoryTest : StringSpec({

    val latitud = -33.69
    val longitud = -71.21

    val climaEsperado = ClimaDto(
        current = ClimaActualDto(
            temperature_2m = 20.0,
            relative_humidity_2m = 60,
            wind_speed_10m = 10.0,
            weather_code = 0
        )
    )

    "El repositorio devuelve los datos de la API" {

        runTest {

            val apiService = mockk<ClimaApiService>()

            coEvery {
                apiService.obtenerClima(
                    latitud,
                    longitud,
                    any()
                )
            } returns climaEsperado

            val repository = ClimaRepository(apiService)

            val resultado = repository.obtenerClima(
                latitud,
                longitud
            )

            resultado shouldBe climaEsperado
        }
    }

    "El repositorio envia los parametros correctos" {

        runTest {

            val apiService = mockk<ClimaApiService>()

            coEvery {
                apiService.obtenerClima(
                    any(),
                    any(),
                    any()
                )
            } returns climaEsperado

            val repository = ClimaRepository(apiService)

            repository.obtenerClima(latitud, longitud)

            coVerify(exactly = 1) {
                apiService.obtenerClima(
                    latitud,
                    longitud,
                    "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
                )
            }
        }
    }

    "El repositorio propaga los errores de conexion" {

        runTest {

            val apiService = mockk<ClimaApiService>()

            coEvery {
                apiService.obtenerClima(
                    latitud,
                    longitud,
                    any()
                )
            } throws IOException("Sin conexion")

            val repository = ClimaRepository(apiService)

            val error = shouldThrow<IOException> {
                repository.obtenerClima(
                    latitud,
                    longitud
                )
            }

            error.message shouldBe "Sin conexion"
        }
    }
})
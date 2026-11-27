package com.example.monitoreosilo

import com.example.monitoreosilo.network.ClimaActualDto
import com.example.monitoreosilo.network.ClimaDto
import com.example.monitoreosilo.repository.ClimaRepository
import com.example.monitoreosilo.ui.viewmodel.ClimaViewModel
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest : StringSpec({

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

    val dispatcher = StandardTestDispatcher()

    beforeTest {
        Dispatchers.setMain(dispatcher)
    }

    afterTest {
        Dispatchers.resetMain()
    }

    "El estado inicial no contiene datos ni errores" {

        val repository = mockk<ClimaRepository>()
        val viewModel = ClimaViewModel(repository)

        viewModel.clima.value shouldBe null
        viewModel.cargando.value shouldBe false
        viewModel.error.value shouldBe null
    }

    "Una consulta exitosa obtiene los datos del clima" {

        runTest(dispatcher) {

            val repository = mockk<ClimaRepository>()

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } returns climaEsperado

            val viewModel = ClimaViewModel(repository)

            viewModel.obtenerClima(latitud, longitud)

            advanceUntilIdle()

            viewModel.clima.value shouldBe climaEsperado
            viewModel.error.value shouldBe null
            viewModel.cargando.value shouldBe false

            coVerify(exactly = 1) {
                repository.obtenerClima(latitud, longitud)
            }
        }
    }

    "Una consulta fallida muestra un mensaje de error" {

        runTest(dispatcher) {

            val repository = mockk<ClimaRepository>()

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } throws IOException("Sin conexion")

            val viewModel = ClimaViewModel(repository)

            viewModel.obtenerClima(latitud, longitud)

            advanceUntilIdle()

            viewModel.clima.value shouldBe null
            viewModel.error.value shouldBe
                    "No se pudo obtener el clima"

            viewModel.cargando.value shouldBe false
        }
    }

    "El estado de carga se activa durante la consulta" {

        runTest(dispatcher) {

            val repository = mockk<ClimaRepository>()

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } coAnswers {
                delay(1000)
                climaEsperado
            }

            val viewModel = ClimaViewModel(repository)

            viewModel.obtenerClima(latitud, longitud)

            runCurrent()

            viewModel.cargando.value shouldBe true

            advanceUntilIdle()

            viewModel.cargando.value shouldBe false
            viewModel.clima.value shouldBe climaEsperado
        }
    }

    "No se realiza otra consulta mientras esta cargando" {

        runTest(dispatcher) {

            val repository = mockk<ClimaRepository>()

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } coAnswers {
                delay(1000)
                climaEsperado
            }

            val viewModel = ClimaViewModel(repository)

            viewModel.obtenerClima(latitud, longitud)

            runCurrent()

            viewModel.obtenerClima(latitud, longitud)

            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.obtenerClima(latitud, longitud)
            }
        }
    }

    "Un reintento exitoso elimina el error anterior" {

        runTest(dispatcher) {

            val repository = mockk<ClimaRepository>()

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } throws IOException("Sin conexion")

            val viewModel = ClimaViewModel(repository)

            viewModel.obtenerClima(latitud, longitud)

            advanceUntilIdle()

            viewModel.error.value shouldBe
                    "No se pudo obtener el clima"

            coEvery {
                repository.obtenerClima(latitud, longitud)
            } returns climaEsperado

            viewModel.obtenerClima(latitud, longitud)

            advanceUntilIdle()

            viewModel.error.value shouldBe null
            viewModel.clima.value shouldBe climaEsperado
            viewModel.cargando.value shouldBe false
        }
    }
})
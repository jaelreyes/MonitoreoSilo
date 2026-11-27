package com.example.monitoreosilo.repository

import com.example.monitoreosilo.network.ClimaApiService
import com.example.monitoreosilo.network.ClimaDto
import com.example.monitoreosilo.network.ClimaRetrofitClient

class ClimaRepository(
    private val apiService: ClimaApiService =
        ClimaRetrofitClient.apiService
) {

    suspend fun obtenerClima(
        latitud: Double,
        longitud: Double
    ): ClimaDto {

        return apiService.obtenerClima(
            latitud,
            longitud
        )
    }
}
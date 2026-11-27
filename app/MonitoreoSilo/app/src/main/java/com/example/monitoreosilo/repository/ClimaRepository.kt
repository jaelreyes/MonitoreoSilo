package com.example.monitoreosilo.repository

import com.example.monitoreosilo.network.ClimaDto
import com.example.monitoreosilo.network.ClimaRetrofitClient

class ClimaRepository {

    suspend fun obtenerClima(
        latitud: Double,
        longitud: Double
    ): ClimaDto {
        return ClimaRetrofitClient.apiService.obtenerClima(
            latitud,
            longitud
        )
    }
}
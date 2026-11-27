package com.example.monitoreosilo.network

import retrofit2.http.GET
import retrofit2.http.Query

interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun obtenerClima(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") datos: String =
            "temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
    ): ClimaDto
}
package com.example.monitoreosilo.network

data class ClimaDto(
    val current: ClimaActualDto
)

data class ClimaActualDto(
    val temperature_2m: Double,
    val relative_humidity_2m: Int,
    val wind_speed_10m: Double,
    val weather_code: Int
)
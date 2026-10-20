package com.example.monitoreosilo.network

data class SiloDto(
    val id: Long,
    val idGranja: Long,
    val codigo: String,
    val capacidadTotal: Double,
    val nivelActual: Double,
    val estadoSilo: String,
    val fechaActualizacion: String,
    val tipoAlimento: String? = null
)
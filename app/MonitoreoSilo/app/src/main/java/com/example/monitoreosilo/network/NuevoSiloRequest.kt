package com.example.monitoreosilo.network

data class NuevoSiloRequest(
    val idGranja: Long,
    val codigo: String,
    val tipoAlimento: String,
    val capacidadTotal: Double,
    val nivelActual: Double
)

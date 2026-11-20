package com.example.monitoreosilo.network

data class ActualizarSiloRequest(
    val codigo: String,
    val tipoAlimento: String,
    val capacidadTotal: Double
)

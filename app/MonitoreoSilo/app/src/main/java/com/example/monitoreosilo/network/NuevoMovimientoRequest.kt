package com.example.monitoreosilo.network

data class NuevoMovimientoRequest(
    val idSilo: Long,
    val tipoMovimiento: String,
    val cantidad: Double,
    val idUsuario: Long
)
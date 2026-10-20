package com.example.monitoreosilo.network

data class MovimientoDto(
    val id: Long,
    val idSilo: Long,
    val tipoMovimiento: String,
    val cantidad: Double,
    val fecha: String,
    val idUsuario: Long,
    val nivelAnterior: Double? = null,
    val nivelPosterior: Double? = null,
    val observaciones: String? = null,
    val idReposicion: Long? = null
)
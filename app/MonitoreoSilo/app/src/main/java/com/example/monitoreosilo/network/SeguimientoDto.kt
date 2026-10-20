package com.example.monitoreosilo.network

data class SeguimientoDto(
    val id: Long, val idSilo: Long, val tipo: String, val estado: String,
    val descripcion: String, val respuesta: String?, val idUsuario: Long,
    val idResponsable: Long?, val idMovimiento: Long?, val fecha: String,
    val fechaActualizacion: String, val fechaProgramada: String?,
    val cantidadProgramada: Double? = null, val cantidadRecibida: Double? = null
)
data class NuevoSeguimientoRequest(
    val idSilo: Long, val tipo: String, val descripcion: String, val fechaProgramada: String? = null,
    val cantidadProgramada: Double? = null
)
data class CerrarSeguimientoRequest(val respuesta: String)

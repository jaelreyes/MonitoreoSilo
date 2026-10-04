package com.example.monitoreosilo.network

data class AlertaDto(
    val id: Long,
    val idSilo: Long,
    val tipo: String,
    val mensaje: String,
    val fecha: String,
    val leida: Boolean
)
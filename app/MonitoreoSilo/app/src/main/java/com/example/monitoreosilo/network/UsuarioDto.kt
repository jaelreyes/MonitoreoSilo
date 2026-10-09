package com.example.monitoreosilo.network

data class UsuarioDto(
    val id: Long,
    val rut: String,
    val nombre: String,
    val rol: String,
    val idGranja: Long,
    val token: String? = null
)

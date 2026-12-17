package com.example.monitoreosilo.ui.viewmodel

import java.time.LocalDateTime
import java.time.format.DateTimeParseException

private fun String.decimal() = trim().replace(',', '.').toDoubleOrNull()?.takeIf(Double::isFinite)

data class ValidacionSilo(
    val codigo: String?, val alimento: String?, val capacidad: String?, val nivel: String?,
    val capacidadKg: Double?, val nivelKg: Double?
) {
    val valido get() = codigo == null && alimento == null && capacidad == null && nivel == null
}

fun validarSilo(codigo: String, alimento: String, capacidad: String, nivel: String,
                nivelExistente: Double? = null): ValidacionSilo {
    val total = capacidad.decimal()
    val actual = nivelExistente ?: nivel.decimal()
    return ValidacionSilo(
        if (codigo.isBlank()) "Ingresa un código." else null,
        if (alimento.isBlank()) "Ingresa el tipo de alimento." else null,
        when {
            total == null || total <= 0 -> "Debe ser un número mayor que cero."
            nivelExistente != null && total < nivelExistente -> "La capacidad no puede ser menor al nivel actual."
            else -> null
        },
        if (nivelExistente == null && (actual == null || actual < 0 || (total != null && actual > total)))
            "Debe estar entre 0 y la capacidad total." else null,
        total, actual
    )
}

data class ErroresSeguimiento(
    val descripcion: String? = null, val cantidad: String? = null,
    val fecha: String? = null, val respuesta: String? = null
) {
    val primero get() = descripcion ?: cantidad ?: fecha ?: respuesta
}

fun validarSeguimiento(tipo: String, descripcion: String, fecha: String?, cantidad: String,
                       capacidad: Double?, ahora: LocalDateTime = LocalDateTime.now()): ErroresSeguimiento {
    val detalle = if (descripcion.isBlank() || descripcion.trim().length > 500)
        "Ingresa una descripción de 1 a 500 caracteres." else null
    if (tipo != "REPOSICION") return ErroresSeguimiento(descripcion = detalle)
    val kilos = cantidad.decimal()
    val llegada = try { fecha?.let(LocalDateTime::parse) } catch (_: DateTimeParseException) { null }
    return ErroresSeguimiento(detalle, when {
        kilos == null || kilos <= 0 -> "Ingresa la cantidad a reponer en kilos, mayor a cero."
        capacidad != null && kilos > capacidad -> "La cantidad programada supera la capacidad total del silo."
        else -> null
    }, if (llegada == null || llegada.isBefore(ahora)) "Indica una fecha futura para la reposición." else null)
}

fun validarCierre(respuesta: String) = ErroresSeguimiento(
    respuesta = if (respuesta.isBlank() || respuesta.trim().length > 500)
        "Ingresa una respuesta de 1 a 500 caracteres." else null
)

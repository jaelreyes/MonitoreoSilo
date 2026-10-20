package com.example.monitoreosilo.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "silos")
data class Silo(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val idGranja: Long,
    val codigo: String,
    val capacidadTotal: Double,
    val nivelActual: Double,
    val estadoSilo: EstadoSilo,
    val fechaActualizacion: LocalDateTime,
    val tipoAlimento: String? = null
) {
    val porcentajeDisponible: Int
        get() = if (capacidadTotal > 0) ((nivelActual / capacidadTotal) * 100).toInt() else 0
}
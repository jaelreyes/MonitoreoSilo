package com.example.monitoreosilo.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "movimientos")
data class Movimiento(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val idSilo: Long,
    val tipoMovimiento: TipoMovimiento,
    val cantidad: Double,
    val fecha: LocalDateTime,
    val idUsuario: Long,
    val nivelAnterior: Double? = null,
    val nivelPosterior: Double? = null,
    val observaciones: String? = null,
    val idReposicion: Long? = null
)
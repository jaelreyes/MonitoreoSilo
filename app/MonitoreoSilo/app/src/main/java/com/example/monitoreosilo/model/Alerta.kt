package com.example.monitoreosilo.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "alertas")
data class Alerta(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val idSilo: Long,
    val tipo: EstadoSilo,
    val mensaje: String,
    val fecha: LocalDateTime,
    val leida: Boolean
)
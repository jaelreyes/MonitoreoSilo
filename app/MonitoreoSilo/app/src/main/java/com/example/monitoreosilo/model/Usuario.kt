package com.example.monitoreosilo.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class Usuario(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val rut: String,
    val nombre: String,
    val rol: RolUsuario,
    val idGranja: Long
)
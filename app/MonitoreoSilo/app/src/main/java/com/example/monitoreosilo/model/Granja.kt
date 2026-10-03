package com.example.monitoreosilo.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "granjas")
data class Granja(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String,
    val ubicacion: String
)
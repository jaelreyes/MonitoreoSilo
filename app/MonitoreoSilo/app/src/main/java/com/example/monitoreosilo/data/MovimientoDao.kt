package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.monitoreosilo.model.Movimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface MovimientoDao {

    // RF2: registrar y consultar movimientos (cargas, descargas, consumo)
    @Query("SELECT * FROM movimientos WHERE idSilo = :siloId ORDER BY fecha DESC")
    fun obtenerMovimientosPorSilo(siloId: Long): Flow<List<Movimiento>>

    @Insert
    suspend fun insertarMovimiento(movimiento: Movimiento): Long
}
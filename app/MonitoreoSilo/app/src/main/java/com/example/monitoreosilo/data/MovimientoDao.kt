package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.monitoreosilo.model.Movimiento
import kotlinx.coroutines.flow.Flow

@Dao
interface MovimientoDao {

    @Query(
        "SELECT * FROM movimientos " +
                "WHERE idSilo = :siloId " +
                "ORDER BY fecha DESC"
    )
    fun obtenerMovimientosPorSilo(
        siloId: Long
    ): Flow<List<Movimiento>>

    @Query(
        "SELECT m.* FROM movimientos AS m " +
                "INNER JOIN silos AS s ON m.idSilo = s.id " +
                "WHERE s.idGranja = :idGranja " +
                "ORDER BY m.fecha DESC"
    )
    fun obtenerMovimientosPorGranja(
        idGranja: Long
    ): Flow<List<Movimiento>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMovimiento(
        movimiento: Movimiento
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMovimientos(
        movimientos: List<Movimiento>
    )
}
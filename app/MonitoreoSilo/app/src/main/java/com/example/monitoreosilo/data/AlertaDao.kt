package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.monitoreosilo.model.Alerta
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertaDao {

    @Query("SELECT * FROM alertas ORDER BY fecha DESC")
    fun obtenerAlertas(): Flow<List<Alerta>>

    @Query(
        "SELECT * FROM alertas " +
                "WHERE leida = 0 " +
                "ORDER BY fecha DESC"
    )
    fun obtenerAlertasNoLeidas(): Flow<List<Alerta>>

    @Query(
        "SELECT * FROM alertas " +
                "WHERE idSilo IN (" +
                "SELECT id FROM silos WHERE idGranja = :idGranja" +
                ") ORDER BY fecha DESC"
    )
    fun obtenerAlertasPorGranja(
        idGranja: Long
    ): Flow<List<Alerta>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAlerta(
        alerta: Alerta
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAlertas(
        alertas: List<Alerta>
    )

    @Update
    suspend fun actualizarAlerta(
        alerta: Alerta
    )
}
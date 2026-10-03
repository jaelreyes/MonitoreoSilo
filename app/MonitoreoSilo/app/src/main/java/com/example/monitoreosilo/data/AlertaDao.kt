package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.monitoreosilo.model.Alerta
import kotlinx.coroutines.flow.Flow

@Dao
interface AlertaDao {

    // RF6: revisar historial de alertas
    @Query("SELECT * FROM alertas ORDER BY fecha DESC")
    fun obtenerAlertas(): Flow<List<Alerta>>

    @Query("SELECT * FROM alertas WHERE leida = 0 ORDER BY fecha DESC")
    fun obtenerAlertasNoLeidas(): Flow<List<Alerta>>

    @Insert
    suspend fun insertarAlerta(alerta: Alerta): Long

    @Update
    suspend fun actualizarAlerta(alerta: Alerta)
}
package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.monitoreosilo.model.Granja
import kotlinx.coroutines.flow.Flow

@Dao
interface GranjaDao {

    @Query("SELECT * FROM granjas ORDER BY nombre ASC")
    fun obtenerGranjas(): Flow<List<Granja>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarGranjas(granjas: List<Granja>)
}
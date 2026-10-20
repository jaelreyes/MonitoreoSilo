package com.example.monitoreosilo.data
import androidx.room.*
import com.example.monitoreosilo.model.SeguimientoSilo
import kotlinx.coroutines.flow.Flow
@Dao
interface SeguimientoDao {
    @Query("SELECT * FROM seguimientos_silo WHERE idSilo = :idSilo ORDER BY fecha DESC, id DESC")
    fun obtenerPorSilo(idSilo: Long): Flow<List<SeguimientoSilo>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(datos: List<SeguimientoSilo>)
}

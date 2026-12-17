
package com.example.monitoreosilo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Transaction
import com.example.monitoreosilo.model.Silo
import kotlinx.coroutines.flow.Flow

@Dao
interface SiloDao {

    // RF4: listado de silos con su estado,
    // para que el supervisor detecte problemas rápido
    @Query("SELECT * FROM silos WHERE idGranja = :idGranja ORDER BY codigo ASC")
    fun obtenerSilosPorGranja(idGranja: Long): Flow<List<Silo>>

    // RF1: consultar el nivel actual de un silo específico
    @Query("SELECT * FROM silos WHERE id = :siloId")
    fun obtenerSiloPorId(siloId: Long): Flow<Silo?>

    // Para detectar niveles críticos y disparar notificaciones (RF5)
    @Query("SELECT * FROM silos WHERE estadoSilo = 'CRITICO'")
    fun obtenerSilosCriticos(): Flow<List<Silo>>

    // Guardar o actualizar silos obtenidos desde el backend
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarSilos(silos: List<Silo>)

    @Query("SELECT id FROM silos WHERE idGranja = :granja")
    suspend fun idsDeGranja(granja: Long): List<Long>

    // Solo para el listado completo y validado de una granja, nunca para consultas filtradas.
    @Transaction
    suspend fun reconciliar(granja: Long, recibidos: List<Silo>) {
        val ids = recibidos.mapTo(hashSetOf()) { it.id }
        require(ids.size == recibidos.size && recibidos.all { it.idGranja == granja && it.id > 0 })
        idsDeGranja(granja).filterNot(ids::contains).forEach { eliminarSiloPorId(it) }
        insertarSilos(recibidos)
    }

    // Actualizar un silo existente
    @Update
    suspend fun actualizarSilo(silo: Silo)

    // NUEVO: eliminar un silo de Room por su ID
    @Query("DELETE FROM silos WHERE id = :siloId")
    suspend fun eliminarSiloPorId(siloId: Long)

    // NUEVO: consultar si un silo existe en Room
    @Query("SELECT EXISTS(SELECT 1 FROM silos WHERE id = :siloId)")
    suspend fun existeSilo(siloId: Long): Boolean
}

package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.SiloDao
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.model.Silo
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class SiloRepository(
    private val siloDao: SiloDao,
    private val apiService: SiloApiService
) {
    fun obtenerSiloPorId(siloId: Long): Flow<Silo?> {
        return siloDao.obtenerSiloPorId(siloId)
    }

    fun obtenerSilosPorGranja(idGranja: Long): Flow<List<Silo>> {
        return siloDao.obtenerSilosPorGranja(idGranja)
    }

    fun obtenerSilosCriticos(): Flow<List<Silo>> {
        return siloDao.obtenerSilosCriticos()
    }

    suspend fun sincronizarSilosPorGranja(idGranja: Long) {
        try {
            val response = apiService.obtenerSilosPorGranja(idGranja)
            if (response.isSuccessful) {
                val silos = response.body()?.map { dto ->
                    Silo(
                        id = dto.id,
                        idGranja = dto.idGranja,
                        codigo = dto.codigo,
                        capacidadTotal = dto.capacidadTotal,
                        nivelActual = dto.nivelActual,
                        estadoSilo = EstadoSilo.valueOf(dto.estadoSilo),
                        fechaActualizacion = LocalDateTime.parse(dto.fechaActualizacion)
                    )
                } ?: emptyList()
                siloDao.insertarSilos(silos)
            }
        } catch (e: Exception) {
            // sin conexión: se mantiene lo que ya hay en Room
        }
    }
}
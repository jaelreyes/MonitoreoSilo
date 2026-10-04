package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.MovimientoDao
import com.example.monitoreosilo.model.Movimiento
import com.example.monitoreosilo.network.NuevoMovimientoRequest
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.Flow

class MovimientoRepository(
    private val movimientoDao: MovimientoDao,
    private val apiService: SiloApiService
) {

    fun obtenerMovimientosPorSilo(idSilo: Long): Flow<List<Movimiento>> {
        return movimientoDao.obtenerMovimientosPorSilo(idSilo)
    }

    // Este es distinto: el operario SIEMPRE necesita internet para registrar un movimiento,
    // porque debe quedar guardado en el backend (fuente de verdad compartida)
    suspend fun registrarMovimiento(request: NuevoMovimientoRequest): Boolean {
        return try {
            val response = apiService.registrarMovimiento(request)
            response.isSuccessful
        } catch (e: Exception) {
            false
        }
    }
}
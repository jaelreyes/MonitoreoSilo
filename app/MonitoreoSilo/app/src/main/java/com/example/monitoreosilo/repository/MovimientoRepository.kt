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

    suspend fun sincronizarMovimientos(idSilo: Long) {
        try {
            val response = apiService.obtenerMovimientosPorSilo(idSilo)
            if (response.isSuccessful) {
                val movimientos = response.body()?.map { dto ->
                    Movimiento(
                        id = dto.id,
                        idSilo = dto.idSilo,
                        tipoMovimiento = com.example.monitoreosilo.model.TipoMovimiento.valueOf(dto.tipoMovimiento),
                        cantidad = dto.cantidad,
                        fecha = java.time.LocalDateTime.parse(dto.fecha),
                        idUsuario = dto.idUsuario
                    )
                } ?: emptyList()
                movimientos.forEach { movimientoDao.insertarMovimiento(it) }
            }
        } catch (e: Exception) {
            // sin conexión: se mantiene lo que ya hay en Room
        }
    }
}
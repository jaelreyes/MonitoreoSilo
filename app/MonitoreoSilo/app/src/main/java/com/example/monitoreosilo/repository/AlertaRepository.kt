package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.AlertaDao
import com.example.monitoreosilo.model.Alerta
import com.example.monitoreosilo.model.EstadoSilo
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class AlertaRepository(
    private val alertaDao: AlertaDao,
    private val apiService: SiloApiService
) {

    fun obtenerAlertasNoLeidas(): Flow<List<Alerta>> {
        return alertaDao.obtenerAlertasNoLeidas()
    }

    suspend fun sincronizarAlertas() {
        try {
            val response = apiService.obtenerAlertas()
            if (response.isSuccessful) {
                val alertas = response.body()?.map { dto ->
                    Alerta(
                        id = dto.id,
                        idSilo = dto.idSilo,
                        tipo = EstadoSilo.valueOf(dto.tipo),
                        mensaje = dto.mensaje,
                        fecha = LocalDateTime.parse(dto.fecha),
                        leida = dto.leida
                    )
                } ?: emptyList()
                // Insertamos una por una porque no tenemos un "insertarAlertas" en lote
                alertas.forEach { alertaDao.insertarAlerta(it) }
            }
        } catch (e: Exception) {
            // sin conexión: se mantiene lo que ya hay en Room
        }
    }
}
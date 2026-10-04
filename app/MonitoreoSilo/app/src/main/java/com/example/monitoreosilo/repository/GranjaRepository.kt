package com.example.monitoreosilo.repository

import com.example.monitoreosilo.data.GranjaDao
import com.example.monitoreosilo.model.Granja
import com.example.monitoreosilo.network.SiloApiService
import kotlinx.coroutines.flow.Flow

class GranjaRepository(
    private val granjaDao: GranjaDao,
    private val apiService: SiloApiService
) {

    // La pantalla siempre observa esto. No le importa si el dato vino de internet o no.
    fun obtenerGranjas(): Flow<List<Granja>> {
        return granjaDao.obtenerGranjas()
    }

    // Esto se llama cuando SÍ hay internet, para refrescar la copia local
    suspend fun sincronizarGranjas() {
        try {
            val response = apiService.obtenerGranjas()
            if (response.isSuccessful) {
                val granjasDto = response.body() ?: emptyList()
                val granjas = granjasDto.map { dto ->
                    Granja(id = dto.id, nombre = dto.nombre, ubicacion = dto.ubicacion)
                }
                granjaDao.insertarGranjas(granjas)
            }
        } catch (e: Exception) {
            // Sin internet, o el backend no respondió: no hacemos nada,
            // la pantalla sigue mostrando lo que ya había en Room
        }
    }
}
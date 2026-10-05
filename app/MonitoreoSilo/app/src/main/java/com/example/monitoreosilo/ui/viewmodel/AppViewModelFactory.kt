package com.example.monitoreosilo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository

class AppViewModelFactory(context: Context) : ViewModelProvider.Factory {

    private val database = AppDatabase.getInstance(context)
    private val apiService = RetrofitClient.apiService

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SesionViewModel::class.java) -> {
                SesionViewModel(database.usuarioDao(), apiService) as T
            }
            modelClass.isAssignableFrom(SiloListViewModel::class.java) -> {
                val siloRepository = SiloRepository(database.siloDao(), apiService)
                SiloListViewModel(siloRepository) as T
            }
            modelClass.isAssignableFrom(SiloDetailViewModel::class.java) -> {
                val siloRepository = SiloRepository(database.siloDao(), apiService)
                val movimientoRepository =
                    MovimientoRepository(database.movimientoDao(), apiService)
                SiloDetailViewModel(siloRepository, movimientoRepository) as T

            }
            modelClass.isAssignableFrom(MovimientoViewModel::class.java) -> {
                val movimientoRepository = MovimientoRepository(database.movimientoDao(), apiService)
                MovimientoViewModel(movimientoRepository) as T
            }
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}
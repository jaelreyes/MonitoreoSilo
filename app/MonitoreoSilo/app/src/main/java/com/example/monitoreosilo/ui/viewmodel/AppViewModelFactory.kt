package com.example.monitoreosilo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository

class AppViewModelFactory(
    context: Context
) : ViewModelProvider.Factory {

    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val apiService = RetrofitClient.apiService

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SesionViewModel::class.java) -> {
                SesionViewModel(
                    database.usuarioDao(),
                    apiService,
                    appContext
                ) as T
            }

            modelClass.isAssignableFrom(SiloListViewModel::class.java) -> {
                val siloRepository = SiloRepository(
                    database.siloDao(),
                    apiService
                )

                SiloListViewModel(siloRepository) as T
            }

            modelClass.isAssignableFrom(SiloDetailViewModel::class.java) -> {
                val siloRepository = SiloRepository(
                    database.siloDao(),
                    apiService
                )

                val movimientoRepository = MovimientoRepository(
                    database.movimientoDao(),
                    apiService
                )

                SiloDetailViewModel(
                    siloRepository,
                    movimientoRepository
                ) as T
            }

            modelClass.isAssignableFrom(MovimientoViewModel::class.java) -> {
                val movimientoRepository = MovimientoRepository(
                    database.movimientoDao(),
                    apiService
                )

                val siloRepository = SiloRepository(
                    database.siloDao(),
                    apiService
                )

                MovimientoViewModel(
                    movimientoRepository,
                    siloRepository
                ) as T
            }

            modelClass.isAssignableFrom(AlertaViewModel::class.java) -> {
                val alertaRepository = AlertaRepository(
                    database.alertaDao(),
                    apiService
                )

                val siloRepository = SiloRepository(
                    database.siloDao(),
                    apiService
                )

                AlertaViewModel(
                    alertaRepository,
                    siloRepository
                ) as T
            }

            modelClass.isAssignableFrom(GranjaViewModel::class.java) -> {
                val granjaRepository = GranjaRepository(
                    database.granjaDao(),
                    apiService
                )

                GranjaViewModel(granjaRepository) as T
            }

            modelClass.isAssignableFrom(ResumenViewModel::class.java) -> {
                val siloRepository = SiloRepository(
                    database.siloDao(),
                    apiService
                )

                val movimientoRepository = MovimientoRepository(
                    database.movimientoDao(),
                    apiService
                )

                val granjaRepository = GranjaRepository(
                    database.granjaDao(),
                    apiService
                )

                ResumenViewModel(
                    siloRepository,
                    movimientoRepository,
                    granjaRepository
                ) as T
            }

            else -> throw IllegalArgumentException(
                "ViewModel desconocido: ${modelClass.name}"
            )
        }
    }
}
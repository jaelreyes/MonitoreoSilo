
package com.example.monitoreosilo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.network.RetrofitClient
import com.example.monitoreosilo.repository.SeguimientoRepository
import com.example.monitoreosilo.repository.AlertaRepository
import com.example.monitoreosilo.repository.GranjaRepository
import com.example.monitoreosilo.repository.MovimientoRepository
import com.example.monitoreosilo.repository.SiloRepository

class AppViewModelFactory(context: Context) : ViewModelProvider.Factory {

    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val apiService = RetrofitClient.apiService
    private val cuentas by lazy { com.example.monitoreosilo.repository.CuentaRepository(RetrofitClient.cuentas) }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass == RegistroViewModel::class.java -> RegistroViewModel(cuentas) as T
            modelClass == RecuperacionViewModel::class.java -> RecuperacionViewModel(cuentas) as T
            modelClass == PerfilViewModel::class.java -> PerfilViewModel(cuentas) as T
            modelClass == UsuarioAdminViewModel::class.java -> UsuarioAdminViewModel(cuentas) as T

            modelClass.isAssignableFrom(SeguimientoViewModel::class.java) ->
                SeguimientoViewModel(
                    SeguimientoRepository(
                        database.seguimientoDao(),
                        apiService
                    ),
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    ),
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(SesionViewModel::class.java) ->
                SesionViewModel(
                    database.usuarioDao(),
                    apiService,
                    appContext
                ) as T

            modelClass.isAssignableFrom(SeleccionMovimientoViewModel::class.java) ->
                SeleccionMovimientoViewModel(
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    ),
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(SiloListViewModel::class.java) ->
                SiloListViewModel(
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    )
                ) as T

            // NUEVO: administración de silos para JEFATURA
            modelClass.isAssignableFrom(SiloAdminViewModel::class.java) ->
                SiloAdminViewModel(
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(SiloDetailViewModel::class.java) ->
                SiloDetailViewModel(
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    ),
                    MovimientoRepository(
                        database.movimientoDao(),
                        apiService
                    ),
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(MovimientoViewModel::class.java) ->
                MovimientoViewModel(
                    MovimientoRepository(
                        database.movimientoDao(),
                        apiService
                    ),
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    ),
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    ),
                    SeguimientoRepository(
                        database.seguimientoDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(AlertaViewModel::class.java) ->
                AlertaViewModel(
                    AlertaRepository(
                        database.alertaDao(),
                        apiService
                    ),
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    ),
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(GranjaViewModel::class.java) ->
                GranjaViewModel(
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    )
                ) as T

            modelClass.isAssignableFrom(ResumenViewModel::class.java) ->
                ResumenViewModel(
                    SiloRepository(
                        database.siloDao(),
                        apiService
                    ),
                    MovimientoRepository(
                        database.movimientoDao(),
                        apiService
                    ),
                    GranjaRepository(
                        database.granjaDao(),
                        apiService
                    )
                ) as T

            else -> throw IllegalArgumentException(
                "ViewModel desconocido: ${modelClass.name}"
            )
        }
    }
}

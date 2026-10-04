package com.example.monitoreosilo.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.monitoreosilo.data.AppDatabase
import com.example.monitoreosilo.network.RetrofitClient

class AppViewModelFactory(context: Context) : ViewModelProvider.Factory {

    private val database = AppDatabase.getInstance(context)
    private val apiService = RetrofitClient.apiService

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(SesionViewModel::class.java) -> {
                SesionViewModel(database.usuarioDao(), apiService) as T
            }
            // Acá iremos agregando el resto de ViewModels a medida que los creemos
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}
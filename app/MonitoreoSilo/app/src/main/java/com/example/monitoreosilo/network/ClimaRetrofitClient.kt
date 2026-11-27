package com.example.monitoreosilo.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ClimaRetrofitClient {

    val apiService: ClimaApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiService::class.java)
    }
}
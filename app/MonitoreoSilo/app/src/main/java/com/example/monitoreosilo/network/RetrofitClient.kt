package com.example.monitoreosilo.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private const val BASE_URL = "http://10.0.2.2:8080/api/"

    private val logging = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BASIC
    }
    private val cliente = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val esLogin = original.url.encodedPath.endsWith("/auth/login")
            val token = if (esLogin) null else CredencialApi.token()
            val nueva = original.newBuilder().apply {
                if (!esLogin && original.header("Authorization") == null && token != null)
                    header("Authorization", "Bearer $token")
            }.build()
            val respuesta = chain.proceed(nueva)
            if (!esLogin && respuesta.code == 401) {
                val usado = nueva.header("Authorization")?.removePrefix("Bearer ")
                CredencialApi.marcarVencida(usado)
            }
            respuesta
        }
        .addInterceptor(logging)
        .build()

    val apiService: SiloApiService by lazy {
        Retrofit.Builder().baseUrl(BASE_URL).client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(SiloApiService::class.java)
    }
}

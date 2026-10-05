package com.example.monitoreosilo.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.POST
import retrofit2.http.Path

interface SiloApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<UsuarioDto>

    // Granjas
    @GET("granjas")
    suspend fun obtenerGranjas(): Response<List<GranjaDto>>

    // Usuarios
    @GET("usuarios")
    suspend fun obtenerUsuarios(): Response<List<UsuarioDto>>

    // Silos
    @GET("silos")
    suspend fun obtenerSilos(): Response<List<SiloDto>>

    @GET("silos/granja/{idGranja}")
    suspend fun obtenerSilosPorGranja(@Path("idGranja") idGranja: Long): Response<List<SiloDto>>

    // Movimientos
    @GET("movimientos/silo/{idSilo}")
    suspend fun obtenerMovimientosPorSilo(@Path("idSilo") idSilo: Long): Response<List<MovimientoDto>>

    @POST("movimientos")
    suspend fun registrarMovimiento(@Body movimiento: NuevoMovimientoRequest): Response<MovimientoDto>

    // Alertas
    @GET("alertas")
    suspend fun obtenerAlertas(): Response<List<AlertaDto>>

    @GET("alertas/no-leidas")
    suspend fun obtenerAlertasNoLeidas(): Response<List<AlertaDto>>

    @PUT("alertas/{id}/marcar-leida")
    suspend fun marcarAlertaLeida(@Path("id") id: Long): Response<AlertaDto>
}
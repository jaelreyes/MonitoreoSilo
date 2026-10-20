package com.example.monitoreosilo.network

import retrofit2.Response
import retrofit2.http.*

interface SiloApiService {
    @GET("seguimientos/silo/{idSilo}")
    suspend fun obtenerSeguimientos(@Path("idSilo") idSilo: Long): Response<List<SeguimientoDto>>
    @POST("seguimientos")
    suspend fun crearSeguimiento(@Body datos: NuevoSeguimientoRequest): Response<SeguimientoDto>
    @PUT("seguimientos/{id}/cerrar")
    suspend fun cerrarSeguimiento(@Path("id") id: Long, @Body datos: CerrarSeguimientoRequest): Response<SeguimientoDto>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<UsuarioDto>

    @POST("auth/logout")
    suspend fun logout(@Header("Authorization") authorization: String): Response<Unit>

    @GET("granjas")
    suspend fun obtenerGranjas(): Response<List<GranjaDto>>

    @GET("usuarios")
    suspend fun obtenerUsuarios(): Response<List<UsuarioDto>>

    @GET("silos")
    suspend fun obtenerSilos(): Response<List<SiloDto>>

    @GET("silos/granja/{idGranja}")
    suspend fun obtenerSilosPorGranja(@Path("idGranja") idGranja: Long): Response<List<SiloDto>>

    @GET("movimientos/silo/{idSilo}")
    suspend fun obtenerMovimientosPorSilo(@Path("idSilo") idSilo: Long): Response<List<MovimientoDto>>

    @POST("movimientos")
    suspend fun registrarMovimiento(@Body movimiento: NuevoMovimientoRequest): Response<MovimientoDto>

    @GET("alertas")
    suspend fun obtenerAlertas(): Response<List<AlertaDto>>

    @GET("alertas/no-leidas")
    suspend fun obtenerAlertasNoLeidas(): Response<List<AlertaDto>>

    @PUT("alertas/{id}/marcar-leida")
    suspend fun marcarAlertaLeida(@Path("id") id: Long): Response<AlertaDto>
}


package com.example.monitoreosilo.network

import retrofit2.Response
import retrofit2.http.*

interface SiloApiService {

    // SEGUIMIENTOS

    @GET("seguimientos/silo/{idSilo}")
    suspend fun obtenerSeguimientos(
        @Path("idSilo") idSilo: Long
    ): Response<List<SeguimientoDto>>

    @POST("seguimientos")
    suspend fun crearSeguimiento(
        @Body datos: NuevoSeguimientoRequest
    ): Response<SeguimientoDto>

    @PUT("seguimientos/{id}/cerrar")
    suspend fun cerrarSeguimiento(
        @Path("id") id: Long,
        @Body datos: CerrarSeguimientoRequest
    ): Response<SeguimientoDto>


    // AUTENTICACIÓN

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): Response<UsuarioDto>

    @POST("auth/logout")
    suspend fun logout(
        @Header("Authorization") authorization: String
    ): Response<Unit>


    // GRANJAS

    @GET("granjas")
    suspend fun obtenerGranjas(): Response<List<GranjaDto>>


    // USUARIOS

    @GET("usuarios")
    suspend fun obtenerUsuarios(): Response<List<UsuarioDto>>


    // SILOS

    @GET("silos")
    suspend fun obtenerSilos(): Response<List<SiloDto>>

    @GET("silos/granja/{idGranja}")
    suspend fun obtenerSilosPorGranja(
        @Path("idGranja") idGranja: Long
    ): Response<List<SiloDto>>

    // NUEVO: crear silo (JEFATURA)
    @POST("silos")
    suspend fun crearSilo(
        @Body datos: NuevoSiloRequest
    ): Response<SiloDto>

    // NUEVO: editar silo (JEFATURA)
    @PUT("silos/{id}")
    suspend fun actualizarSilo(
        @Path("id") id: Long,
        @Body datos: ActualizarSiloRequest
    ): Response<SiloDto>

    // NUEVO: eliminar silo (JEFATURA)
    @DELETE("silos/{id}")
    suspend fun eliminarSilo(
        @Path("id") id: Long
    ): Response<Unit>


    // MOVIMIENTOS

    @GET("movimientos/silo/{idSilo}")
    suspend fun obtenerMovimientosPorSilo(
        @Path("idSilo") idSilo: Long
    ): Response<List<MovimientoDto>>

    @POST("movimientos")
    suspend fun registrarMovimiento(
        @Body movimiento: NuevoMovimientoRequest
    ): Response<MovimientoDto>

    // ALERTAS

    @GET("alertas")
    suspend fun obtenerAlertas(): Response<List<AlertaDto>>

    // Marcar una alerta como leída
    @PUT("alertas/{id}/marcar-leida")
    suspend fun marcarAlertaLeida(
        @Path("id") idAlerta: Long
    ): Response<AlertaDto>

}

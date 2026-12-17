package com.example.monitoreosilo.network

import com.example.monitoreosilo.model.RolUsuario
import retrofit2.Response
import retrofit2.http.*

enum class EstadoCuenta { ACTIVA, PENDIENTE, DESACTIVADA }

data class PerfilDto(val id: Long, val rut: String, val nombre: String, val rol: RolUsuario,
                     val idGranja: Long?, val estado: EstadoCuenta)
data class GranjaAsignable(val id: Long, val nombre: String)
class Registro(val nombre: String, val rut: String, val password: String)
class Solicitud(val rut: String)
class Confirmacion(val rut: String, val codigo: String, val nueva: String)
class Nombre(val nombre: String)
class CambioPassword(val actual: String, val nueva: String)
class Alta(val nombre: String, val rut: String, val password: String, val rol: RolUsuario, val idGranja: Long)
class Edicion(val nombre: String, val rol: RolUsuario, val idGranja: Long)
class Activacion(val activa: Boolean)
class Verificacion(val identidadVerificada: Boolean)
class CodigoTemporal(val codigo: String, val vence: String)

interface CuentaApi {
    @POST("auth/registro") suspend fun registrar(@Body datos: Registro): Response<Unit>
    @POST("auth/recuperacion/solicitar") suspend fun solicitar(@Body datos: Solicitud): Response<Unit>
    @POST("auth/recuperacion/confirmar") suspend fun confirmar(@Body datos: Confirmacion): Response<Unit>
    @GET("usuarios/me") suspend fun perfil(): Response<PerfilDto>
    @PUT("usuarios/me") suspend fun modificar(@Body datos: Nombre): Response<PerfilDto>
    @PUT("usuarios/me/password") suspend fun cambiar(@Body datos: CambioPassword): Response<Unit>
    @GET("admin/usuarios") suspend fun usuarios(): Response<List<PerfilDto>>
    @GET("admin/granjas") suspend fun granjas(): Response<List<GranjaAsignable>>
    @POST("admin/usuarios") suspend fun crear(@Body datos: Alta): Response<PerfilDto>
    @PUT("admin/usuarios/{id}") suspend fun editar(@Path("id") id: Long, @Body datos: Edicion): Response<PerfilDto>
    @PATCH("admin/usuarios/{id}/estado") suspend fun estado(@Path("id") id: Long, @Body datos: Activacion): Response<PerfilDto>
    @GET("admin/recuperaciones") suspend fun pendientes(): Response<List<PerfilDto>>
    @POST("admin/usuarios/{id}/recuperacion")
    suspend fun emitir(@Path("id") id: Long, @Body datos: Verificacion): Response<CodigoTemporal>
}

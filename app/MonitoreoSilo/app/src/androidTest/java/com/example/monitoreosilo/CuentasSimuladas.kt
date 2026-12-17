package com.example.monitoreosilo

import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.network.*
import retrofit2.Response

internal class CuentasSimuladas : CuentaApi {
    private val usuario = PerfilDto(1, "12345678-5", "Ana Demo", RolUsuario.OPERARIO, 1, EstadoCuenta.ACTIVA)
    override suspend fun registrar(datos: Registro) = Response.success<Unit>(202,null)
    override suspend fun solicitar(datos: Solicitud) = Response.success<Unit>(202,null)
    override suspend fun confirmar(datos: Confirmacion) = Response.success<Unit>(204,null)
    override suspend fun perfil() = Response.success(usuario)
    override suspend fun modificar(datos: Nombre) = Response.success(usuario.copy(nombre = datos.nombre))
    override suspend fun cambiar(datos: CambioPassword) = Response.success<Unit>(204,null)
    override suspend fun usuarios() = Response.success(listOf(
        usuario.copy(idGranja = null, estado = EstadoCuenta.PENDIENTE),
        usuario.copy(id = 2, nombre = "Diego Prueba", rut = "11111111-1")
    ))
    override suspend fun granjas() = Response.success(listOf(GranjaAsignable(1,"Central")))
    override suspend fun pendientes() = Response.success(listOf(usuario))
    override suspend fun crear(datos: Alta) = Response.success(usuario)
    override suspend fun editar(id: Long, datos: Edicion) = Response.success(usuario)
    override suspend fun estado(id: Long, datos: Activacion) = Response.success(usuario)
    override suspend fun emitir(id: Long, datos: Verificacion) = Response.success(CodigoTemporal("simulado","2030-01-01T01:00:00Z"))
}

package com.example.monitoreosilo

import com.example.monitoreosilo.network.*
import kotlinx.coroutines.CompletableDeferred
import retrofit2.Response

/** Respuestas locales. Cualquier escritura inesperada hace fallar la prueba. */
internal class ApiInterfazPrueba : SiloApiService {
    val acceso = CompletableDeferred<Response<UsuarioDto>>()
    val silo = SiloDto(7, 1, "SILO-DEMO", 1000.0, 120.0, "CRITICO", "2026-05-12T09:00:00", "Maíz")
    override suspend fun login(request: LoginRequest) = acceso.await()
    override suspend fun obtenerGranjas() = Response.success(listOf(GranjaDto(1, "Granja Demo", "Sur")))
    override suspend fun obtenerSilosPorGranja(idGranja: Long) = Response.success(listOf(silo).filter { it.idGranja == idGranja })
    override suspend fun obtenerMovimientosPorSilo(idSilo: Long) = Response.success(emptyList<MovimientoDto>())
    override suspend fun obtenerSeguimientos(idSilo: Long) = Response.success(emptyList<SeguimientoDto>())
    override suspend fun obtenerAlertas() = Response.success(emptyList<AlertaDto>())

    private fun inesperada(): Nothing = throw AssertionError("Operación de API inesperada en una prueba visual")
    override suspend fun crearSeguimiento(datos: NuevoSeguimientoRequest) = inesperada()
    override suspend fun cerrarSeguimiento(id: Long, datos: CerrarSeguimientoRequest) = inesperada()
    override suspend fun logout(authorization: String) = inesperada()
    override suspend fun obtenerUsuarios() = inesperada()
    override suspend fun obtenerSilos() = inesperada()
    override suspend fun crearSilo(datos: NuevoSiloRequest) = inesperada()
    override suspend fun actualizarSilo(id: Long, datos: ActualizarSiloRequest) = inesperada()
    override suspend fun eliminarSilo(id: Long) = inesperada()
    override suspend fun registrarMovimiento(movimiento: NuevoMovimientoRequest) = inesperada()
    override suspend fun marcarAlertaLeida(idAlerta: Long) = inesperada()
}

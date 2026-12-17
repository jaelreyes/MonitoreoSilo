package com.example.monitoreosilo.repository
import com.example.monitoreosilo.data.SeguimientoDao
import com.example.monitoreosilo.model.SeguimientoSilo
import com.example.monitoreosilo.network.*
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDateTime

class SeguimientoRepository(private val dao: SeguimientoDao, private val api: SiloApiService) {
    fun obtener(idSilo: Long) = dao.obtenerPorSilo(idSilo)
    private fun <T> cuerpo(r: Response<T>): T {
        if (!r.isSuccessful) {
            r.errorBody()?.close()
            throw Rechazo("No se pudo completar la operación (${r.code()}).")
        }
        return r.body() ?: throw Rechazo("El servidor no devolvió los datos.")
    }
    private fun SeguimientoDto.entidad() = SeguimientoSilo(
        id, idSilo, tipo, estado, descripcion, respuesta, idUsuario, idResponsable, idMovimiento,
        LocalDateTime.parse(fecha), LocalDateTime.parse(fechaActualizacion), fechaProgramada?.let(LocalDateTime::parse), cantidadProgramada, cantidadRecibida
    )
    private class Rechazo(mensaje: String) : IllegalStateException(mensaje)

    private suspend fun ejecutar(accion: suspend () -> Unit): Result<Unit> = try {
        accion(); Result.success(Unit)
    } catch (e: CancellationException) { throw e }
    catch (e: IOException) { Result.failure(IllegalStateException("No se pudo contactar al servidor. Los cambios requieren conexión.", e)) }
    catch (e: Exception) { Result.failure(if (e is Rechazo) e else IllegalStateException("No se pudo completar la operación de seguimientos.", e)) }
    suspend fun sincronizar(idSilo: Long) = ejecutar {
        dao.insertar(cuerpo(api.obtenerSeguimientos(idSilo)).map { it.entidad() })
    }
    suspend fun crear(datos: NuevoSeguimientoRequest) = ejecutar {
        dao.insertar(listOf(cuerpo(api.crearSeguimiento(datos)).entidad()))
    }
    suspend fun cerrar(id: Long, respuesta: String) = ejecutar {
        dao.insertar(listOf(cuerpo(api.cerrarSeguimiento(id, CerrarSeguimientoRequest(respuesta))).entidad()))
    }
}

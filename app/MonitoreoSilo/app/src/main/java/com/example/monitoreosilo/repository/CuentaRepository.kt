package com.example.monitoreosilo.repository

import com.example.monitoreosilo.network.*
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

class CuentaRepository(private val api: CuentaApi) {
    private suspend fun <T> ejecutar(mensaje: String = "Revisa los datos ingresados",
                                     accion: suspend () -> T): Result<T> = try {
        Result.success(accion())
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        Result.failure(IllegalStateException("Sin conexión con el servidor. Vuelve a intentar."))
    } catch (e: Fallo) {
        Result.failure(IllegalStateException(when (e.estado) {
            400 -> mensaje
            401 -> "Vuelve a iniciar sesión"
            403 -> "No tienes permiso para esta operación"
            409 -> "La solicitud ya cambió o el RUT está registrado. Actualiza la lista."
            else -> "No se completó la operación (${e.estado})"
        }))
    } catch (e: Exception) {
        Result.failure(IllegalStateException("No se pudo procesar la respuesta"))
    }

    private class Fallo(val estado: Int) : Exception()
    private fun Response<*>.verificar() {
        if (!isSuccessful) {
            errorBody()?.close()
            throw Fallo(code())
        }
    }
    private fun <T> Response<T>.datos(): T {
        verificar()
        return checkNotNull(body())
    }

    suspend fun registrar(d: Registro) = ejecutar { api.registrar(d).verificar() }
    suspend fun solicitar(rut: String) = ejecutar { api.solicitar(Solicitud(rut)).verificar() }
    suspend fun confirmar(d: Confirmacion) = ejecutar("Código inválido o vencido. Solicita otro si agotaste los intentos.") {
        api.confirmar(d).verificar()
    }
    suspend fun perfil() = ejecutar { api.perfil().datos() }
    suspend fun modificar(nombre: String) = ejecutar { api.modificar(Nombre(nombre)).datos() }
    suspend fun cambiar(d: CambioPassword) = ejecutar("Revisa tu contraseña actual y la nueva") {
        api.cambiar(d).verificar()
    }
    suspend fun usuarios() = ejecutar { api.usuarios().datos() }
    suspend fun granjas() = ejecutar { api.granjas().datos() }
    suspend fun pendientes() = ejecutar { api.pendientes().datos() }
    suspend fun crear(d: Alta) = ejecutar { api.crear(d).datos() }
    suspend fun editar(id: Long, d: Edicion) = ejecutar { api.editar(id,d).datos() }
    suspend fun estado(id: Long, activa: Boolean) = ejecutar { api.estado(id,Activacion(activa)).datos() }
    suspend fun emitir(id: Long) = ejecutar { api.emitir(id,Verificacion(true)).datos() }
}

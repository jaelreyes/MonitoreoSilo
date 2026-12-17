package com.example.monitoreosilo.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Campo(val etiqueta: String, val privado: Boolean = false) {
    NOMBRE("Nombre completo"), RUT("RUT"), ACTUAL("Contraseña actual", true),
    CLAVE("Contraseña", true), NUEVA("Nueva contraseña", true),
    REPETIR("Confirmar contraseña", true), CODIGO("Código temporal", true)
}

typealias Campos = Map<Campo, String>

fun Campos.texto(c: Campo) = get(c).orEmpty()
fun Campos.rut() = texto(Campo.RUT).trim().replace(".", "").uppercase()

data class RespuestaCuenta(
    val cargando: Boolean = false, val errores: Map<Campo, String> = emptyMap(),
    val error: String? = null, val mensaje: String? = null
)

abstract class CuentaViewModel : ViewModel() {
    private val _respuesta = MutableStateFlow(RespuestaCuenta())
    val respuesta = _respuesta.asStateFlow()

    fun limpiar() {
        if (!respuesta.value.cargando) _respuesta.value = RespuestaCuenta()
    }

    fun corregir(c: Campo) {
        _respuesta.update { it.copy(errores = it.errores - c, error = null, mensaje = null) }
    }

    protected fun error(mensaje: String) { _respuesta.value = RespuestaCuenta(error = mensaje) }

    protected fun validar(d: Campos, vararg campos: Campo): Boolean {
        if (respuesta.value.cargando) return false
        val errores = mutableMapOf<Campo, String>()
        val clave = d.texto(if (Campo.NUEVA in campos) Campo.NUEVA else Campo.CLAVE)
        for (campo in campos) {
            val valor = d.texto(campo)
            val problema = when {
                valor.isBlank() -> "Campo obligatorio"
                campo == Campo.NOMBRE && (valor.trim().length !in 2..100 ||
                    !valor.trim().matches(Regex("[\\p{L}][\\p{L}\\p{M} '’.-]*"))) -> "Ingresa un nombre válido"
                campo == Campo.RUT && !d.rut().matches(Regex("[0-9]{7,8}-[0-9K]")) -> "Usa el formato 12345678-5"
                campo == Campo.RUT && Campo.CLAVE in campos && !digitoValido(d.rut()) -> "Revisa el dígito verificador"
                campo == Campo.REPETIR && valor != clave -> "Las contraseñas no coinciden"
                campo == Campo.NUEVA && valor == d[Campo.ACTUAL] -> "Elige una contraseña diferente"
                campo in listOf(Campo.CLAVE, Campo.NUEVA) && (valor.length < 8 ||
                    valor.toByteArray().size > 72 || valor.none(Char::isDigit) || valor.none(Char::isLetter)) ->
                    "Usa 8 caracteres o más, letras y números. Máximo 72 bytes."
                else -> null
            }
            if (problema != null) errores[campo] = problema
        }
        _respuesta.value = RespuestaCuenta(errores = errores)
        return errores.isEmpty()
    }

    private fun digitoValido(rut: String): Boolean {
        val suma = rut.dropLast(2).reversed().mapIndexed { i, n -> n.digitToInt() * (2 + i % 6) }.sum()
        return rut.first() != '0' && "0K987654321"[suma % 11] == rut.last()
    }

    protected fun ejecutar(mensaje: String? = null, accion: suspend () -> Unit) {
        if (respuesta.value.cargando) return
        _respuesta.value = RespuestaCuenta(cargando = true)
        viewModelScope.launch {
            try {
                accion()
                _respuesta.value = RespuestaCuenta(mensaje = mensaje)
            } catch (e: CancellationException) {
                _respuesta.value = RespuestaCuenta()
                throw e
            } catch (e: IllegalStateException) {
                error(e.message ?: "Operación no disponible")
            } catch (_: Exception) {
                error("No se pudo completar la operación")
            }
        }
    }
}

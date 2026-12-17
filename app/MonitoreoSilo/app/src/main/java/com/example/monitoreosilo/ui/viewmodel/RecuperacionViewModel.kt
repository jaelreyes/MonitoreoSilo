package com.example.monitoreosilo.ui.viewmodel

import com.example.monitoreosilo.network.Confirmacion
import com.example.monitoreosilo.repository.CuentaRepository
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import kotlinx.coroutines.flow.*

class RecuperacionViewModel(private val repo: CuentaRepository) : CuentaViewModel() {
    enum class Paso { SOLICITAR, CONFIRMAR, LISTO }
    private val _paso = MutableStateFlow(Paso.SOLICITAR)
    val paso = _paso.asStateFlow()

    fun cambiarPaso(confirmar: Boolean) {
        if (respuesta.value.cargando) return
        limpiar()
        _paso.value = if (confirmar) Paso.CONFIRMAR else Paso.SOLICITAR
    }

    fun enviar(d: Campos) {
        when (paso.value) {
            Paso.SOLICITAR -> if (validar(d, RUT)) ejecutar("Si corresponde, la solicitud quedará disponible para administración.") {
                repo.solicitar(d.rut()).getOrThrow()
                _paso.value = Paso.CONFIRMAR
            }
            Paso.CONFIRMAR -> if (validar(d, RUT, CODIGO, NUEVA, REPETIR)) ejecutar("Contraseña actualizada. Ya puedes iniciar sesión.") {
                repo.confirmar(Confirmacion(d.rut(), d.texto(CODIGO).trim(), d.texto(NUEVA))).getOrThrow()
                _paso.value = Paso.LISTO
            }
            Paso.LISTO -> Unit
        }
    }
}

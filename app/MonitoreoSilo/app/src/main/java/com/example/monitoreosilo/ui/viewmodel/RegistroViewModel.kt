package com.example.monitoreosilo.ui.viewmodel

import com.example.monitoreosilo.network.Registro
import com.example.monitoreosilo.repository.CuentaRepository
import com.example.monitoreosilo.ui.viewmodel.Campo.*

class RegistroViewModel(private val repo: CuentaRepository) : CuentaViewModel() {
    fun registrar(d: Campos) {
        if (respuesta.value.mensaje != null || !validar(d, NOMBRE, RUT, CLAVE, REPETIR)) return
        val datos = Registro(d.texto(NOMBRE).trim(), d.rut(), d.texto(CLAVE))
        ejecutar("Solicitud recibida. Si corresponde, un administrador deberá aprobarla y asignar tu granja.") {
            repo.registrar(datos).getOrThrow()
        }
    }
}

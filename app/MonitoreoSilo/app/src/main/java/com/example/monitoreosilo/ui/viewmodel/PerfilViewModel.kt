package com.example.monitoreosilo.ui.viewmodel

import com.example.monitoreosilo.network.*
import com.example.monitoreosilo.repository.CuentaRepository
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import kotlinx.coroutines.flow.*

class PerfilViewModel(private val repo: CuentaRepository) : CuentaViewModel() {
    private val _perfil = MutableStateFlow<PerfilDto?>(null)
    val perfil = _perfil.asStateFlow()

    fun cargar(actualizar: suspend (PerfilDto) -> Unit) = ejecutar {
        val p = repo.perfil().getOrThrow()
        actualizar(p)
        _perfil.value = p
    }

    fun guardar(d: Campos, actualizar: suspend (PerfilDto) -> Unit) {
        if (validar(d, NOMBRE)) ejecutar("Nombre actualizado") {
            val p = repo.modificar(d.texto(NOMBRE).trim()).getOrThrow()
            actualizar(p)
            _perfil.value = p
        }
    }

    fun cambiar(d: Campos, salir: () -> Unit) {
        if (validar(d, ACTUAL, NUEVA, REPETIR)) ejecutar {
            repo.cambiar(CambioPassword(d.texto(ACTUAL), d.texto(NUEVA))).getOrThrow()
            salir()
        }
    }
}

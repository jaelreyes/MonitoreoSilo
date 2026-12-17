package com.example.monitoreosilo.ui.viewmodel

import com.example.monitoreosilo.network.*
import com.example.monitoreosilo.model.RolUsuario
import com.example.monitoreosilo.repository.CuentaRepository
import com.example.monitoreosilo.ui.viewmodel.Campo.*
import kotlinx.coroutines.flow.*

data class ListaCuentas(
    val usuarios: List<PerfilDto> = emptyList(),
    val granjas: List<GranjaAsignable> = emptyList(),
    val solicitudes: Set<Long> = emptySet()
) {
    fun filtrar(texto: String, estado: EstadoCuenta?, recuperacion: Boolean) = usuarios.filter {
        (estado == null || it.estado == estado) && (!recuperacion || it.id in solicitudes) &&
            (it.nombre.contains(texto.trim(), true) ||
                it.rut.contains(texto.trim().replace(".", ""), true))
    }
}

class UsuarioAdminViewModel(private val repo: CuentaRepository) : CuentaViewModel() {
    private val _lista = MutableStateFlow(ListaCuentas())
    val lista = _lista.asStateFlow()

    fun cargar() = ejecutar {
        _lista.value = ListaCuentas(repo.usuarios().getOrThrow(), repo.granjas().getOrThrow(),
            repo.pendientes().getOrThrow().map { it.id }.toSet())
    }

    private fun incorporar(u: PerfilDto) {
        _lista.update { it.copy(usuarios = listOf(u) + it.usuarios.filterNot { p -> p.id == u.id },
            solicitudes = it.solicitudes - u.id) }
    }

    fun errorGranja(id: Long?) = if (id == null || lista.value.granjas.none { it.id == id })
        "Selecciona una granja válida" else null

    fun validarFormulario(usuario: PerfilDto?, d: Campos, granja: Long?): Boolean {
        val camposOk = if (usuario == null) validar(d, NOMBRE, RUT, CLAVE, REPETIR) else validar(d, NOMBRE)
        return camposOk && errorGranja(granja) == null
    }

    fun guardar(idPropio: Long, usuario: PerfilDto?, d: Campos, rol: RolUsuario, granja: Long?,
                aprobar: Boolean, terminado: () -> Unit) {
        if (respuesta.value.cargando) return
        if (usuario?.id == idPropio) return error("Usa Mi perfil para editar tus datos")
        if (!validarFormulario(usuario, d, granja)) {
            if (respuesta.value.errores.isEmpty()) errorGranja(granja)?.let { error(it) }
            return
        }
        val idGranja = requireNotNull(granja)
        val nombre = d.texto(NOMBRE).trim()
        ejecutar("Cuenta guardada") {
            if (usuario == null) {
                incorporar(repo.crear(Alta(nombre, d.rut(), d.texto(CLAVE), rol, idGranja)).getOrThrow())
            } else {
                incorporar(repo.editar(usuario.id, Edicion(nombre, rol, idGranja)).getOrThrow())
                if (aprobar && usuario.estado == EstadoCuenta.PENDIENTE)
                    incorporar(repo.estado(usuario.id, true).getOrElse {
                        throw IllegalStateException("Datos guardados. Falta activar la cuenta. Vuelve a intentarlo.")
                    })
            }
            terminado()
        }
    }

    fun cambiarEstado(idPropio: Long, usuario: PerfilDto) {
        if (usuario.id == idPropio || respuesta.value.cargando) return
        if (usuario.idGranja == null) return error("Asigna una granja antes de activar")
        ejecutar("Estado actualizado") {
            incorporar(repo.estado(usuario.id, usuario.estado != EstadoCuenta.ACTIVA).getOrThrow())
        }
    }

    fun emitir(idPropio: Long, id: Long, mostrar: (CodigoTemporal) -> Unit) {
        if (id == idPropio || id !in lista.value.solicitudes) return
        ejecutar {
            val codigo = repo.emitir(id).getOrThrow()
            _lista.update { it.copy(solicitudes = it.solicitudes - id) }
            mostrar(codigo)
        }
    }
}

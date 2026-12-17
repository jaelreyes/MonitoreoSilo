package com.example.monitoreosilo.model

enum class RolUsuario {
    OPERARIO,
    SUPERVISOR,
    JEFATURA,
    ADMINISTRADOR;

    val operativo get() = this == OPERARIO || this == SUPERVISOR || this == JEFATURA
    val revisaAlertas get() = this == OPERARIO || this == SUPERVISOR
}

enum class EstadoSilo {
    NORMAL,
    ADVERTENCIA,
    CRITICO
}

enum class TipoMovimiento {
    CARGA,
    DESCARGA,
    CONSUMO
}

package com.example.monitoreosilo.model

enum class RolUsuario {
    OPERARIO,
    SUPERVISOR,
    JEFATURA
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
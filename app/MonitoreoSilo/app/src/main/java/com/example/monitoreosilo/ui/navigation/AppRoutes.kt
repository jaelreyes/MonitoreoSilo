package com.example.monitoreosilo.ui.navigation

object AppRoutes {
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERACION = "recuperacion"
    const val PERFIL = "perfil"
    const val PENDIENTES = "solicitudes_pendientes"
    const val USUARIOS = "usuarios"
    const val RECUPERACIONES = "recuperaciones"
    const val HOME = "home"
    const val SILOS = "silos"
    const val SILO_DETALLE = "silo_detalle/{idSilo}"
    const val REGISTRAR_MOVIMIENTO = "registrar_movimiento/{idSilo}"
    const val ALERTAS = "alertas"
    const val GRANJAS = "granjas"
    const val RESUMEN = "resumen"

    // Funciones auxiliares para construir la ruta real con el id reemplazado
    fun siloDetalle(idSilo: Long) = "silo_detalle/$idSilo"
    fun registrarMovimiento(idSilo: Long) = "registrar_movimiento/$idSilo"
}

package com.example.monitoreosilo.model
import java.time.LocalDate

data class EstimacionConsumo(val promedioDiario: Double? = null, val diasRestantes: Double? = null)

/** Solo CONSUMO; siete días calendario completos anteriores al corte, con registro en cada día. */
fun estimarConsumo(silo: Silo, movimientos: List<Movimiento>, corte: LocalDate): EstimacionConsumo {
    val dias = (1L..7L).map { corte.minusDays(it) }.toSet()
    val consumos = movimientos.filter {
        it.idSilo == silo.id && it.tipoMovimiento == TipoMovimiento.CONSUMO &&
            it.fecha.toLocalDate() in dias && it.cantidad.isFinite() && it.cantidad > 0
    }
    if (consumos.map { it.fecha.toLocalDate() }.toSet() != dias) return EstimacionConsumo()
    val promedio = consumos.sumOf { it.cantidad } / 7.0
    if (!promedio.isFinite() || promedio <= 0) return EstimacionConsumo()
    val diasRestantes = silo.nivelActual / promedio
    return EstimacionConsumo(promedio, diasRestantes.takeIf { it.isFinite() && it >= 0 })
}

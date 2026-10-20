package com.example.monitoreosilo.model
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class EstimacionConsumoTest {
    private val corte = LocalDate.of(2026, 10, 20)
    private val silo = Silo(1L, 1L, "SILO", 1000.0, 500.0, EstadoSilo.NORMAL, corte.atStartOfDay())
    private fun consumo(dia: Long, cantidad: Double = 100.0) = Movimiento(
        id = dia, idSilo = 1L, tipoMovimiento = TipoMovimiento.CONSUMO,
        cantidad = cantidad, fecha = corte.minusDays(dia).atTime(18,0), idUsuario = 1L
    )
    @Test fun sieteDiasCompletosYExclusionDeCargas() {
        val lista = (1L..7L).map { consumo(it) } + consumo(1, 999.0).copy(tipoMovimiento = TipoMovimiento.CARGA)
        val r = estimarConsumo(silo, lista, corte)
        assertEquals(100.0, r.promedioDiario!!, 0.0001); assertEquals(5.0, r.diasRestantes!!, 0.0001)
    }
    @Test fun faltaUnDiaNoSeEstima() {
        assertNull(estimarConsumo(silo, (1L..6L).map { consumo(it) }, corte).promedioDiario)
    }
    @Test fun descargasHoyFuturosYOtroSiloNoCompletanLaCobertura() {
        val lista = (1L..6L).map { consumo(it) } + listOf(
            consumo(7).copy(tipoMovimiento = TipoMovimiento.DESCARGA), consumo(0), consumo(-1), consumo(7).copy(idSilo = 2)
        )
        assertNull(estimarConsumo(silo, lista, corte).diasRestantes)
    }
    @Test fun siloVacioTieneCeroDiasSiExisteHistorial() {
        assertEquals(0.0, estimarConsumo(silo.copy(nivelActual = 0.0), (1L..7L).map { consumo(it) }, corte).diasRestantes!!, 0.0001)
    }
}

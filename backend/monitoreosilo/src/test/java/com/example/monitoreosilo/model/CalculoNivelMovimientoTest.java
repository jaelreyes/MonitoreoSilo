package com.example.monitoreosilo.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CalculoNivelMovimientoTest {
    @Test void llenaLaCapacidadConDecimales() {
        assertEquals(0.3, CalculoNivelMovimiento.calcular(0.3, 0.1, TipoMovimiento.CARGA, 0.2));
    }
    @Test void consumoYDescargaPuedenVaciarSinResiduos() {
        double intermedio = CalculoNivelMovimiento.calcular(1000, 0.3, TipoMovimiento.CONSUMO, 0.1);
        assertEquals(0.2, intermedio);
        assertEquals(0.0, CalculoNivelMovimiento.calcular(1000, intermedio, TipoMovimiento.DESCARGA, 0.2));
    }
    @Test void conservaLosLimitesSinRedondearExcesos() {
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(0.3, 0.1, TipoMovimiento.CARGA, 0.20001));
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(1000, 0.2, TipoMovimiento.CONSUMO, 0.20001));
    }
    @Test void rechazaDatosInvalidos() {
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(0, 0, TipoMovimiento.CARGA, 1));
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(1000, Double.NaN, TipoMovimiento.CARGA, 1));
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(1000, 0, TipoMovimiento.CARGA, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> CalculoNivelMovimiento.calcular(1000, 0, TipoMovimiento.CARGA, 0));
    }
}

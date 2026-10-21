package com.example.monitoreosilo.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PoliticaNivelTest {
    @Test void aplicaLosLimitesVeinteYTreinta() {
        assertEquals(EstadoSilo.CRITICO, PoliticaNivel.calcular(19.99));
        assertEquals(EstadoSilo.ADVERTENCIA, PoliticaNivel.calcular(20));
        assertEquals(EstadoSilo.ADVERTENCIA, PoliticaNivel.calcular(30));
        assertEquals(EstadoSilo.NORMAL, PoliticaNivel.calcular(30.01));
    }
    @Test void comparaCantidadesDecimalesSinErroresDeDivision() {
        assertEquals(EstadoSilo.ADVERTENCIA, PoliticaNivel.calcular(0.3, 1.5));
        assertEquals(EstadoSilo.ADVERTENCIA, PoliticaNivel.calcular(0.45, 1.5));
        assertEquals(EstadoSilo.CRITICO, PoliticaNivel.calcular(0.29999, 1.5));
        assertEquals(EstadoSilo.NORMAL, PoliticaNivel.calcular(0.45001, 1.5));
    }
    @Test void rechazaCantidadesInvalidas() {
        assertThrows(IllegalArgumentException.class, () -> PoliticaNivel.calcular(0, 0));
        assertThrows(IllegalArgumentException.class, () -> PoliticaNivel.calcular(2, 1));
        assertThrows(IllegalArgumentException.class, () -> PoliticaNivel.calcular(Double.NaN, 100));
    }
}

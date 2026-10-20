package com.example.monitoreosilo.model;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class RecepcionReposicionTest {
    @Test void parcialYCompleta() {
        var parcial = RecepcionReposicion.calcular(1000.0, 0.0, 400.0);
        assertFalse(parcial.completa()); assertEquals(400.0, parcial.recibida()); assertEquals(600.0, parcial.pendiente());
        var completa = RecepcionReposicion.calcular(1000.0, parcial.recibida(), 600.0);
        assertTrue(completa.completa()); assertEquals(0.0, completa.pendiente());
    }
    @Test void decimalesNoGeneranFalsosPendientes() {
        var r = RecepcionReposicion.calcular(0.3, 0.1, 0.2);
        assertTrue(r.completa()); assertEquals(0.3, r.recibida());
    }
    @Test void rechazaExcesoYDatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> RecepcionReposicion.calcular(1000.0, 400.0, 601.0));
        assertThrows(IllegalArgumentException.class, () -> RecepcionReposicion.calcular(null, null, 100.0));
        assertThrows(IllegalArgumentException.class, () -> RecepcionReposicion.calcular(1000.0, Double.NaN, 100.0));
        assertThrows(IllegalArgumentException.class, () -> RecepcionReposicion.calcular(1000.0, 0.0, Double.POSITIVE_INFINITY));
    }
}

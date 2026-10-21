package com.example.monitoreosilo.model;

import java.math.BigDecimal;

/** Calcula kilos sin acumular diferencias de punto flotante entre movimientos. */
public final class CalculoNivelMovimiento {
    private CalculoNivelMovimiento() {}

    public static double calcular(double capacidad, double nivel, TipoMovimiento tipo, double cantidad) {
        if (!Double.isFinite(capacidad) || capacidad <= 0
                || !Double.isFinite(nivel) || nivel < 0 || nivel > capacidad)
            throw new IllegalArgumentException("El silo tiene una capacidad o nivel inválido");
        if (tipo == null || !Double.isFinite(cantidad) || cantidad <= 0)
            throw new IllegalArgumentException("Indica un tipo y una cantidad válida mayor a cero");

        BigDecimal actual = BigDecimal.valueOf(nivel);
        BigDecimal kilos = BigDecimal.valueOf(cantidad);
        if (tipo == TipoMovimiento.CARGA) {
            BigDecimal capacidadDecimal = BigDecimal.valueOf(capacidad);
            BigDecimal disponible = capacidadDecimal.subtract(actual);
            if (kilos.compareTo(disponible) > 0)
                throw new IllegalArgumentException("La carga supera la capacidad disponible");
            return actual.add(kilos).doubleValue();
        }
        if (kilos.compareTo(actual) > 0)
            throw new IllegalArgumentException("No hay suficiente alimento para este movimiento");
        return actual.subtract(kilos).doubleValue();
    }
}

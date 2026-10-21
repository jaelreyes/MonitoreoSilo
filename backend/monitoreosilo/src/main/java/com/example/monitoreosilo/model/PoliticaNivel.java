package com.example.monitoreosilo.model;

/** Referencia académica: crítico <20; advertencia 20..30; normal >30. */
public final class PoliticaNivel {
    private PoliticaNivel() {}
    public static EstadoSilo calcular(double porcentaje) {
        if (!Double.isFinite(porcentaje) || porcentaje < 0 || porcentaje > 100)
            throw new IllegalArgumentException("Porcentaje inválido");
        if (porcentaje < 20) return EstadoSilo.CRITICO;
        if (porcentaje <= 30) return EstadoSilo.ADVERTENCIA;
        return EstadoSilo.NORMAL;
    }
    /** Compara los umbrales sin dividir cantidades decimales. */
    public static EstadoSilo calcular(double nivel, double capacidad) {
        if (!Double.isFinite(capacidad) || capacidad <= 0
                || !Double.isFinite(nivel) || nivel < 0 || nivel > capacidad)
            throw new IllegalArgumentException("Capacidad o nivel inválido");
        var porcentajeEscalado = java.math.BigDecimal.valueOf(nivel).multiply(java.math.BigDecimal.valueOf(100));
        var total = java.math.BigDecimal.valueOf(capacidad);
        if (porcentajeEscalado.compareTo(total.multiply(java.math.BigDecimal.valueOf(20))) < 0)
            return EstadoSilo.CRITICO;
        if (porcentajeEscalado.compareTo(total.multiply(java.math.BigDecimal.valueOf(30))) <= 0)
            return EstadoSilo.ADVERTENCIA;
        return EstadoSilo.NORMAL;
    }
}

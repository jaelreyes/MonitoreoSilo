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
}

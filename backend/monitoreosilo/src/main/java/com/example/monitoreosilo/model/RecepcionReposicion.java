package com.example.monitoreosilo.model;

import java.math.BigDecimal;

/** Cálculo decimal de recepciones: no redondea una entrega parcial a completada. */
public final class RecepcionReposicion {
    private RecepcionReposicion() {}
    public record Resultado(double recibida, double pendiente, boolean completa) {}
    public static Resultado calcular(Double programada, Double recibida, double carga) {
        if (programada == null || !Double.isFinite(programada) || programada <= 0)
            throw new IllegalArgumentException("Esta reposición no tiene cantidad programada. El supervisor debe cancelarla y crear una con cantidad.");
        if (recibida == null || !Double.isFinite(recibida) || recibida < 0 || recibida > programada)
            throw new IllegalArgumentException("La cantidad recibida de la reposición es inválida");
        if (!Double.isFinite(carga) || carga <= 0)
            throw new IllegalArgumentException("Ingresa una cantidad recibida mayor a cero");
        BigDecimal total = BigDecimal.valueOf(programada);
        BigDecimal anterior = BigDecimal.valueOf(recibida);
        BigDecimal entrada = BigDecimal.valueOf(carga);
        BigDecimal pendiente = total.subtract(anterior);
        if (entrada.compareTo(pendiente) > 0)
            throw new IllegalArgumentException("La cantidad recibida supera lo pendiente de esta reposición");
        BigDecimal nuevo = anterior.add(entrada);
        BigDecimal restante = total.subtract(nuevo);
        return new Resultado(nuevo.doubleValue(), restante.doubleValue(), restante.signum() == 0);
    }
}

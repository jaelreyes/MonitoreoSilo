package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "movimientos")
@Data
public class Movimiento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long idSilo;

    @Enumerated(EnumType.STRING)
    private TipoMovimiento tipoMovimiento;

    private Double cantidad;

    private LocalDateTime fecha;

    private Long idUsuario;

    // Pueden ser null en movimientos anteriores a esta mejora.
    private Double nivelAnterior;

    private Double nivelPosterior;

    @PrePersist
    public void asignarFechaSiFalta() {
        if (fecha == null) {
            fecha = LocalDateTime.now();
        }
    }
}
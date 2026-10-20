package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "silos")
@Data
public class Silo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idGranja;
    private String codigo;
    @Column(length = 120)
    private String tipoAlimento = "No informado";
    private double capacidadTotal;
    private double nivelActual;
    @Enumerated(EnumType.STRING)
    private EstadoSilo estadoSilo;
    private LocalDateTime fechaActualizacion;


    @Transient
    public double getPorcentajeDisponible() {
        return capacidadTotal > 0 ? (nivelActual / capacidadTotal) * 100 : 0;
    }
}

package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "alertas")
@Data
public class Alerta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idSilo;
    @Enumerated(EnumType.STRING)
    private EstadoSilo tipo;
    private String mensaje;
    private LocalDateTime fecha;
    private Boolean leida;

}

package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "seguimientos_silo")
@Data
public class SeguimientoSilo {
    public enum Tipo { INCIDENCIA, REPOSICION }
    public enum Estado { PENDIENTE, PROGRAMADA, RESUELTA, COMPLETADA, CANCELADA }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idSilo;
    @Enumerated(EnumType.STRING) private Tipo tipo;
    @Enumerated(EnumType.STRING) private Estado estado;
    @Column(length = 500) private String descripcion;
    @Column(length = 500) private String respuesta;
    private Long idUsuario;
    private Long idResponsable;
    private Long idMovimiento;
    private LocalDateTime fecha;
    private LocalDateTime fechaActualizacion;
    private LocalDateTime fechaProgramada;
    // Null para registros antiguos que no tenían una cantidad programada.
    private Double cantidadProgramada;
    private Double cantidadRecibida;
}

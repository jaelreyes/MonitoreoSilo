package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "usuarios")
@Data
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long  id;
    private String rut;
    private String nombre;
    @Enumerated(EnumType.STRING)
    private RolUsuario rol;
    private Long idGranja;


}

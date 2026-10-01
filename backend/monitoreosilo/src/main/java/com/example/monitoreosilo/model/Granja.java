package com.example.monitoreosilo.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "granjas")
@Data
public class Granja {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;

    private String ubicacion;
}
package com.example.monitoreosilo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "usuarios")
@Data
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String rut;
    private String nombre;

    @Enumerated(EnumType.STRING)
    private RolUsuario rol;

    private Long idGranja;

    public enum Estado { ACTIVA, PENDIENTE, DESACTIVADA }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Estado estado = Estado.ACTIVA;

    public boolean habilitado() {
        return estado == Estado.ACTIVA && rol != null && idGranja != null;
    }

    @JsonIgnore
    @lombok.ToString.Exclude
    private String password;

    public void asignarPassword(String passwordEnPlano) {
        this.password = Encriptador.encriptar(passwordEnPlano);
    }

    public boolean passwordCoincide(String passwordIngresada) {
        return Encriptador.coincide(passwordIngresada, this.password);
    }
}

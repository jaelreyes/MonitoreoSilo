package com.example.monitoreosilo.dto;

import com.example.monitoreosilo.model.RolUsuario;
import com.example.monitoreosilo.model.Usuario;

// Cada operación recibe únicamente los campos que puede modificar.
public final class Cuentas {
    private Cuentas() {}

    public record Registro(String nombre, String rut, String password) {
        @Override public String toString() { return "Registro protegido"; }
    }
    public record Alta(String nombre, String rut, String password, RolUsuario rol, Long idGranja) {
        @Override public String toString() { return "Alta protegida"; }
    }
    public record Edicion(String nombre, RolUsuario rol, Long idGranja) {}
    public record Activacion(Boolean activa) {}
    public record Nombre(String nombre) {}
    public record CambioPassword(String actual, String nueva) {
        @Override public String toString() { return "Cambio de contraseña protegido"; }
    }
    public record Solicitud(String rut) {}
    public record Confirmacion(String rut, String codigo, String nueva) {
        @Override public String toString() { return "Confirmación protegida"; }
    }
    public record Verificacion(Boolean identidadVerificada) {}
    public record Codigo(String codigo, java.time.Instant vence) {
        @Override public String toString() { return "Código protegido"; }
    }
    public record Perfil(Long id, String rut, String nombre, RolUsuario rol, Long idGranja, Usuario.Estado estado) {
        public static Perfil de(Usuario u) {
            return new Perfil(u.getId(), u.getRut(), u.getNombre(), u.getRol(), u.getIdGranja(), u.getEstado());
        }
    }
}


package com.example.monitoreosilo.seguridad;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class AccesoApi {

    private final UsuarioRepository usuarios;
    private final SiloRepository silos;

    public AccesoApi(UsuarioRepository usuarios, SiloRepository silos) {
        this.usuarios = usuarios;
        this.silos = silos;
    }

    // Obtener usuario autenticado
    public Long idUsuario() {
        var auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Inicia sesión nuevamente"
            );
        }

        return id;
    }

    public Usuario usuario() {
        return usuarios.findById(idUsuario()).filter(Usuario::habilitado).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "El usuario ya no existe"
                )
        );
    }

    // Verificar acceso a una granja
    public boolean puedeVerGranja(Long idGranja) {
        Usuario u = usuario();

        return idGranja != null &&
                (u.getRol() == RolUsuario.SUPERVISOR
                        || u.getRol() == RolUsuario.JEFATURA
                        || (u.getRol() == RolUsuario.OPERARIO && Objects.equals(u.getIdGranja(), idGranja)));
    }

    // Exigir permiso para acceder a una granja
    public void exigirGranja(Long idGranja) {
        if (!puedeVerGranja(idGranja)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "No tienes acceso a esta granja"
            );
        }
    }

    // Obtener silo y verificar acceso
    public Silo exigirSilo(Long idSilo) {
        if (idSilo == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Falta el silo"
            );
        }

        Silo silo = silos.findById(idSilo).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El silo no existe"
                )
        );

        exigirGranja(silo.getIdGranja());

        return silo;
    }

    // Permisos de SUPERVISOR
    public void exigirSupervisor() {
        if (usuario().getRol() != RolUsuario.SUPERVISOR) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo supervisores pueden gestionar reposiciones e incidencias"
            );
        }
    }

    // Permisos para revisar alertas
    public void exigirRevisionAlerta() {
        exigirOperarioOSupervisor();
    }

    // Permisos para reportar incidencias
    public void exigirReporteIncidencia() {
        exigirOperarioOSupervisor();
    }

    private void exigirOperarioOSupervisor() {
        RolUsuario rol = usuario().getRol();
        if (rol != RolUsuario.OPERARIO && rol != RolUsuario.SUPERVISOR)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere operario o supervisor");
    }

    public Usuario exigirAdministrador() {
        Usuario actual = usuario();
        if (actual.getRol() != RolUsuario.ADMINISTRADOR)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Se requiere administrador");
        return actual;
    }

    // Permisos de OPERARIO
    public void exigirOperario() {
        RolUsuario rol = usuario().getRol();

        if (rol != RolUsuario.OPERARIO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo operarios pueden registrar movimientos"
            );
        }
    }

    // NUEVO: Permisos de JEFATURA para administrar silos
    public void exigirJefatura() {
        if (usuario().getRol() != RolUsuario.JEFATURA) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo jefatura puede administrar silos"
            );
        }
    }
}

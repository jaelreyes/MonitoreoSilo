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
        this.usuarios = usuarios; this.silos = silos;
    }
    public Usuario usuario() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Inicia sesión nuevamente");
        return usuarios.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El usuario ya no existe"));
    }
    public boolean puedeVerGranja(Long idGranja) {
        Usuario u = usuario();
        return idGranja != null && (u.getRol() == RolUsuario.SUPERVISOR
                || u.getRol() == RolUsuario.JEFATURA || Objects.equals(u.getIdGranja(), idGranja));
    }
    public void exigirGranja(Long idGranja) {
        if (!puedeVerGranja(idGranja))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta granja");
    }
    public Silo exigirSilo(Long idSilo) {
        if (idSilo == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el silo");
        Silo silo = silos.findById(idSilo).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "El silo no existe"));
        exigirGranja(silo.getIdGranja()); return silo;
    }
    public void exigirSupervisor() {
        if (usuario().getRol() != RolUsuario.SUPERVISOR)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo supervisores pueden gestionar reposiciones e incidencias");
    }
    public void exigirRevisionAlerta() {
        if (usuario().getRol() == RolUsuario.JEFATURA)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Jefatura tiene acceso de consulta");
    }
    public void exigirReporteIncidencia() {
        if (usuario().getRol() == RolUsuario.JEFATURA)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Jefatura tiene acceso de consulta");
    }
    public void exigirOperario() {
        RolUsuario rol = usuario().getRol();

        if (rol != RolUsuario.OPERARIO) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Solo operarios pueden registrar movimientos"
            );
        }
    }
}

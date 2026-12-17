package com.example.monitoreosilo.service;

import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import static com.example.monitoreosilo.service.ValidadorCuenta.*;
import static com.example.monitoreosilo.model.RolUsuario.*;

@Service
@Transactional
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final GranjaRepository granjas;
    private final AccesoApi acceso;
    private final SesionesApi sesiones;
    private final RecuperacionService recuperacion;

    public UsuarioService(UsuarioRepository usuarios, GranjaRepository granjas, AccesoApi acceso,
                          SesionesApi sesiones, RecuperacionService recuperacion) {
        this.usuarios = usuarios;
        this.granjas = granjas;
        this.acceso = acceso;
        this.sesiones = sesiones;
        this.recuperacion = recuperacion;
    }

    private Usuario nuevo(String nombreIngresado, String rut, String clave) {
        Usuario u = new Usuario();
        u.setNombre(nombre(nombreIngresado));
        u.setRut(rutNuevo(rut));
        password(clave);
        u.asignarPassword(clave);
        return u;
    }

    public void solicitar(Registro datos) {
        Usuario u = nuevo(datos.nombre(), datos.rut(), datos.password());
        if (usuarios.findByRut(u.getRut()).isPresent()) return;
        u.setEstado(Usuario.Estado.PENDIENTE);
        u.setRol(OPERARIO);
        usuarios.saveAndFlush(u);
    }

    private void asignar(Usuario u, RolUsuario rol, Long granja) {
        if (rol == null || granja == null || !granjas.existsById(granja))
            throw error("Selecciona un rol y una granja existente");
        u.setRol(rol);
        u.setIdGranja(granja);
    }

    private Perfil crear(Alta datos) {
        Usuario u = nuevo(datos.nombre(), datos.rut(), datos.password());
        asignar(u, datos.rol(), datos.idGranja());
        if (usuarios.findByRut(u.getRut()).isPresent()) throw conflicto("El RUT ya está registrado");
        return Perfil.de(usuarios.saveAndFlush(u));
    }

    public Perfil alta(Alta datos) {
        acceso.exigirAdministrador();
        return crear(datos);
    }

    // Solo lo invoca el inicializador local, nunca un controlador.
    public void primerAdministrador(Alta datos) {
        if (datos.rol() != ADMINISTRADOR || !usuarios.findByRolOrderById(ADMINISTRADOR).isEmpty())
            throw conflicto("Ya existe un administrador o el rol no es válido");
        crear(datos);
    }

    public List<Perfil> listar() {
        acceso.exigirAdministrador();
        return usuarios.findAll().stream().map(Perfil::de).toList();
    }

    public record GranjaAsignable(Long id, String nombre) {}
    public List<GranjaAsignable> granjasAsignables() {
        acceso.exigirAdministrador();
        return granjas.findAll().stream().map(g -> new GranjaAsignable(g.getId(), g.getNombre())).toList();
    }

    private Usuario bloquear(Long id) {
        return usuarios.findLockedById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    private Usuario destino(Long id) {
        // Bloquear en el mismo orden evita bajas cruzadas que dejen el sistema sin administrador.
        var administradores = usuarios.findByRolOrderById(ADMINISTRADOR);
        Usuario actual = acceso.exigirAdministrador();
        if (administradores.stream().noneMatch(u -> u.getId().equals(actual.getId()) && u.habilitado()))
            throw conflicto("La cuenta administradora ya no está habilitada");
        if (actual.getId().equals(id)) throw conflicto("Usa tu perfil. No puedes cambiar tus propios permisos");
        return bloquear(id);
    }

    private void invalidar(Long id) {
        recuperacion.cancelar(id);
        sesiones.revocarUsuario(id);
    }

    public Perfil editar(Long id, Edicion datos) {
        Usuario u = destino(id);
        u.setNombre(nombre(datos.nombre()));
        asignar(u, datos.rol(), datos.idGranja());
        invalidar(id);
        return Perfil.de(u);
    }

    public Perfil estado(Long id, Activacion datos) {
        Usuario u = destino(id);
        if (datos.activa() == null) throw error("Indica si la cuenta estará activa");
        if (datos.activa()) asignar(u, u.getRol(), u.getIdGranja());
        u.setEstado(datos.activa() ? Usuario.Estado.ACTIVA : Usuario.Estado.DESACTIVADA);
        invalidar(id);
        return Perfil.de(u);
    }

    public Perfil renombrar(Nombre datos) {
        Usuario u = bloquear(acceso.idUsuario());
        if (!u.habilitado()) throw error("Cuenta no disponible");
        u.setNombre(nombre(datos.nombre()));
        return Perfil.de(u);
    }

    public void cambiarPassword(CambioPassword datos) {
        Usuario u = bloquear(acceso.idUsuario());
        if (!u.habilitado()) throw error("Cuenta no disponible");
        if (!u.passwordCoincide(datos.actual())) throw error("Contraseña actual incorrecta");
        password(datos.nueva());
        if (datos.nueva().equals(datos.actual())) throw error("Elige una contraseña diferente");
        u.asignarPassword(datos.nueva());
        invalidar(u.getId());
    }

    private ResponseStatusException conflicto(String mensaje) {
        return new ResponseStatusException(HttpStatus.CONFLICT, mensaje);
    }
}

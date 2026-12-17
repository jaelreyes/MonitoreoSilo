package com.example.monitoreosilo.service;

import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.repository.UsuarioRepository;
import com.example.monitoreosilo.seguridad.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import static com.example.monitoreosilo.service.ValidadorCuenta.*;

@Service
@Transactional
public class RecuperacionService {
    private final UsuarioRepository usuarios;
    private final AccesoApi acceso;
    private final SesionesApi sesiones;
    private final SecureRandom azar = new SecureRandom();
    private final Clock reloj;

    // Como las sesiones, las solicitudes se invalidan al reiniciar esta instancia.
    private record SolicitudInterna(byte[] huella, Instant vence, int restantes, Instant pendienteHasta) {
        boolean pendiente(Instant ahora) {
            return pendienteHasta != null && pendienteHasta.isAfter(ahora);
        }

        boolean vigente(Instant ahora) {
            return huella != null && vence.isAfter(ahora);
        }
    }
    private final Map<Long, SolicitudInterna> solicitudes = new ConcurrentHashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public RecuperacionService(UsuarioRepository usuarios, AccesoApi acceso, SesionesApi sesiones) {
        this(usuarios, acceso, sesiones, Clock.systemUTC());
    }

    RecuperacionService(UsuarioRepository usuarios, AccesoApi acceso, SesionesApi sesiones, Clock reloj) {
        this.usuarios = usuarios;
        this.acceso = acceso;
        this.sesiones = sesiones;
        this.reloj = reloj;
    }

    private byte[] huella(String codigo) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(codigo.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public void solicitar(String rut) {
        usuarios.findLockedByRut(normalizar(rut)).filter(Usuario::habilitado).ifPresent(u -> {
            Instant ahora = reloj.instant();
            // Repetir una solicitud pública no reinicia intentos ni invalida un código vigente.
            solicitudes.compute(u.getId(), (id, anterior) -> {
                if (anterior != null && anterior.pendiente(ahora)) return anterior;
                var limite = ahora.plusSeconds(86400);
                if (anterior != null && anterior.vigente(ahora))
                    return new SolicitudInterna(anterior.huella(), anterior.vence(), anterior.restantes(), limite);
                return new SolicitudInterna(null, null, 0, limite);
            });
        });
    }

    public List<Perfil> pendientes() {
        acceso.exigirAdministrador();
        Instant ahora = reloj.instant();
        solicitudes.entrySet().removeIf(e -> !e.getValue().pendiente(ahora) && !e.getValue().vigente(ahora));
        return usuarios.findAllById(solicitudes.keySet()).stream().filter(Usuario::habilitado)
                .filter(u -> {
                    var s = solicitudes.get(u.getId());
                    return s != null && s.pendiente(ahora);
                }).map(Perfil::de).toList();
    }

    public Codigo emitir(Long id, Verificacion datos) {
        Usuario admin = acceso.exigirAdministrador();
        if (admin.getId().equals(id) || !Boolean.TRUE.equals(datos.identidadVerificada()))
            throw error("Otro administrador debe verificar la identidad del titular");
        Usuario usuario = usuarios.findLockedById(id).filter(Usuario::habilitado)
                .orElseThrow(() -> error("Cuenta no disponible"));
        var solicitud = solicitudes.get(usuario.getId());
        Instant ahora = reloj.instant();
        if (solicitud == null || !solicitud.pendiente(ahora))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No hay solicitud pendiente");
        byte[] aleatorio = new byte[16];
        azar.nextBytes(aleatorio);
        String codigo = Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
        boolean reemplazo = solicitud.vigente(ahora);
        Instant vence = reemplazo ? solicitud.vence() : ahora.plusSeconds(600);
        solicitudes.put(id, new SolicitudInterna(huella(codigo), vence,
                reemplazo ? solicitud.restantes() : 5, null));
        return new Codigo(codigo, vence);
    }

    public void confirmar(Confirmacion datos) {
        password(datos.nueva());
        Usuario u = usuarios.findLockedByRut(normalizar(datos.rut())).filter(Usuario::habilitado)
                .orElseThrow(this::invalido);
        Long id = u.getId();
        var s = solicitudes.get(id);
        if (s == null || !s.vigente(reloj.instant())) throw invalido();
        if (datos.codigo() == null || !MessageDigest.isEqual(s.huella(), huella(datos.codigo()))) {
            if (s.restantes() <= 1) cancelar(id);
            else solicitudes.put(id, new SolicitudInterna(s.huella(), s.vence(), s.restantes() - 1, s.pendienteHasta()));
            throw invalido();
        }
        cancelar(id);
        u.asignarPassword(datos.nueva());
        sesiones.revocarUsuario(id);
    }

    private ResponseStatusException invalido() {
        return error("Código inválido o vencido");
    }

    void cancelar(Long id) { solicitudes.remove(id); }
}

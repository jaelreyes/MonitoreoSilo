package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.model.Encriptador;
import java.nio.charset.StandardCharsets;
import com.example.monitoreosilo.repository.UsuarioRepository;
import com.example.monitoreosilo.seguridad.SesionesApi;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    // También consume el coste de BCrypt cuando el RUT no existe.
    private final String hashAuxiliar = Encriptador.encriptar(UUID.randomUUID().toString());
    private final UsuarioRepository usuarios;
    private final SesionesApi sesiones;
    public AuthController(UsuarioRepository usuarios, SesionesApi sesiones) {
        this.usuarios = usuarios; this.sesiones = sesiones;
    }
    public record LoginRequest(String rut, String password) {
        @Override public String toString() { return "Solicitud de acceso protegida"; }
    }
    public record LoginResponse(Long id, String rut, String nombre, String rol,
                                Long idGranja, String token) {
        @Override public String toString() { return "Respuesta de acceso protegida"; }
    }
    @PostMapping("/login")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request == null || request.rut() == null || request.rut().isBlank()
                || request.password() == null || request.password().isBlank())
            return ResponseEntity.badRequest().body(Map.of("message", "Debes indicar RUT y contraseña"));
        String rut = request.rut().trim().replace(".", "").toUpperCase(Locale.ROOT);
        Usuario u = usuarios.findLockedByRut(rut).orElse(null);
        boolean coincide = Encriptador.coincide(request.password(), u == null ? hashAuxiliar : u.getPassword());
        if (u == null || !coincide || u.getEstado() != Usuario.Estado.ACTIVA)
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "RUT o contraseña incorrectos"));
        if (u.getRol() == null || u.getIdGranja() == null)
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "El usuario no tiene rol o granja configurados"));
        if (!Encriptador.esBcrypt(u.getPassword())
                && request.password().getBytes(StandardCharsets.UTF_8).length <= 72) {
            u.asignarPassword(request.password());
            usuarios.save(u);
        }
        return ResponseEntity.ok(new LoginResponse(u.getId(), u.getRut(), u.getNombre(),
                u.getRol().name(), u.getIdGranja(), sesiones.crear(u.getId())));
    }
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestHeader("Authorization") String cabecera) {
        if (cabecera.startsWith("Bearer ")) sesiones.revocar(cabecera.substring(7));
        return ResponseEntity.noContent().build();
    }
}

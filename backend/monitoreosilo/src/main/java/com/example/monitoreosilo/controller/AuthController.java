package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UsuarioRepository usuarioRepository;

    public AuthController(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    public record LoginRequest(String rut, String password) {
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody LoginRequest request
    ) {
        if (request == null
                || request.rut() == null
                || request.rut().isBlank()
                || request.password() == null
                || request.password().isBlank()) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(Map.of(
                            "message",
                            "Debes indicar RUT y contraseña"
                    ));
        }

        String rutNormalizado = request.rut()
                .trim()
                .replace(".", "")
                .toUpperCase(Locale.ROOT);

        Usuario usuario = usuarioRepository
                .findByRut(rutNormalizado)
                .orElse(null);

        if (usuario == null
                || !usuario.passwordCoincide(request.password())) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "RUT o contraseña incorrectos"
                    ));
        }

        return ResponseEntity.ok(usuario);
    }
}
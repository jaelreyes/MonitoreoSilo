package com.example.monitoreosilo.seguridad;
import org.springframework.stereotype.Service;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
@Service
public class SesionesApi {
    private record Sesion(Long idUsuario, Instant vence) {}
    private final ConcurrentHashMap<String, Sesion> sesiones = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    public String crear(Long idUsuario) {
        Instant ahora = Instant.now();
        sesiones.entrySet().removeIf(e -> !e.getValue().vence().isAfter(ahora));
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sesiones.put(hash(token), new Sesion(idUsuario, ahora.plusSeconds(86400)));
        return token;
    }
    public Long identificar(String token) {
        if (token == null || token.length() > 256) return null;
        String clave = hash(token); Sesion sesion = sesiones.get(clave);
        if (sesion == null) return null;
        if (!sesion.vence().isAfter(Instant.now())) { sesiones.remove(clave, sesion); return null; }
        return sesion.idUsuario();
    }
    public void revocarUsuario(Long id) {
        sesiones.entrySet().removeIf(e -> e.getValue().idUsuario().equals(id));
    }

    public void revocar(String token) {
        if (token != null && token.length() <= 256) sesiones.remove(hash(token));
    }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}

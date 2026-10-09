package com.example.monitoreosilo.model;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Encriptador {
    private static final BCryptPasswordEncoder BCRYPT = new BCryptPasswordEncoder(12);
    private Encriptador() {}

    public static String encriptar(String valor) {
        if (valor == null) return null;
        if (valor.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("La contraseña supera el límite de 72 bytes");
        return BCRYPT.encode(valor);
    }

    public static boolean coincide(String valor, String almacenado) {
        if (valor == null || almacenado == null) return false;
        if (esBcrypt(almacenado)) {
            if (valor.getBytes(StandardCharsets.UTF_8).length > 72) return false;
            try { return BCRYPT.matches(valor, almacenado); }
            catch (IllegalArgumentException e) { return false; }
        }
        // Compatibilidad temporal con los usuarios SHA-256 existentes.
        try {
            String antiguo = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(("silo2026$" + valor).getBytes(StandardCharsets.UTF_8)));
            return MessageDigest.isEqual(antiguo.getBytes(StandardCharsets.UTF_8),
                    almacenado.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static boolean esBcrypt(String hash) {
        return hash != null && (hash.startsWith("$2a$") || hash.startsWith("$2b$")
                || hash.startsWith("$2y$"));
    }
}

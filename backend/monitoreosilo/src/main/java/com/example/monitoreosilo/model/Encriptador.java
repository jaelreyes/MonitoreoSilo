package com.example.monitoreosilo.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Encriptador {

    private static final String PREFIJO = "silo2026$";

    private Encriptador() {
    }

    public static String encriptar(String valor) {
        if (valor == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest((PREFIJO + valor).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("No se pudo encriptar la contraseña", e);
        }
    }

    public static boolean coincide(String valorIngresado, String hashAlmacenado) {
        if (valorIngresado == null || hashAlmacenado == null) {
            return false;
        }
        return encriptar(valorIngresado).equals(hashAlmacenado);
    }
}
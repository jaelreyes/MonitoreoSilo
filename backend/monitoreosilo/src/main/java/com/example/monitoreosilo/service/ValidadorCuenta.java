package com.example.monitoreosilo.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class ValidadorCuenta {
    private ValidadorCuenta() {}

    public static String nombre(String valor) {
        String nombre = valor == null ? "" : valor.strip();
        if (nombre.length() < 2 || nombre.length() > 100 || !nombre.matches("[\\p{L}][\\p{L}\\p{M} '’.-]*"))
            throw error("Ingresa un nombre válido de 2 a 100 caracteres");
        return nombre;
    }

    public static String normalizar(String rut) {
        return rut == null ? "" : rut.strip().replace(".", "").toUpperCase(Locale.ROOT);
    }

    // El dígito verificador solo se exige en altas nuevas para conservar los RUT históricos.
    public static String rutNuevo(String valor) {
        String rut = normalizar(valor);
        if (!rut.matches("[1-9][0-9]{6,7}-[0-9K]")) throw error("Formato de RUT incorrecto");
        int suma = 0, factor = 2;
        for (int i = rut.length() - 3; i >= 0; --i) {
            suma += (rut.charAt(i) - '0') * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        if ("0K987654321".charAt(suma % 11) != rut.charAt(rut.length() - 1))
            throw error("Dígito verificador incorrecto");
        return rut;
    }

    public static void password(String valor) {
        if (valor == null || valor.length() < 8 || valor.getBytes(StandardCharsets.UTF_8).length > 72
                || valor.chars().noneMatch(Character::isLetter) || valor.chars().noneMatch(Character::isDigit))
            throw error("Usa al menos 8 caracteres con letras y números y un máximo de 72 bytes");
    }

    static ResponseStatusException error(String mensaje) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje);
    }
}

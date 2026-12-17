package com.example.monitoreosilo.config;

import com.example.monitoreosilo.dto.Cuentas.Alta;
import com.example.monitoreosilo.model.RolUsuario;
import com.example.monitoreosilo.service.UsuarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import java.util.Arrays;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication
@ConditionalOnProperty(name = "app.admin.inicial", havingValue = "true")
public class PrimerAdministrador implements CommandLineRunner {
    private final UsuarioService usuarios;

    public PrimerAdministrador(UsuarioService usuarios) { this.usuarios = usuarios; }

    @Override
    public void run(String... args) {
        var consola = System.console();
        if (consola == null) throw new IllegalStateException("Se requiere una consola interactiva");
        String nombre = consola.readLine("Nombre del primer administrador: ");
        String rut = consola.readLine("RUT: ");
        Long granja = Long.valueOf(consola.readLine("ID de granja existente: "));
        char[] clave = consola.readPassword("Contraseña: ");
        char[] repetir = consola.readPassword("Repetir contraseña: ");
        try {
            if (clave == null || !Arrays.equals(clave, repetir))
                throw new IllegalArgumentException("Las contraseñas no coinciden");
            usuarios.primerAdministrador(new Alta(nombre, rut, new String(clave), RolUsuario.ADMINISTRADOR, granja));
            consola.printf("Administrador creado. Reinicia sin el indicador de alta inicial.%n");
        } finally {
            if (clave != null) Arrays.fill(clave, ' ');
            if (repetir != null) Arrays.fill(repetir, ' ');
        }
    }
}

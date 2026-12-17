package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class CuentaController {
    private final UsuarioService usuarios;
    private final RecuperacionService recuperacion;

    public CuentaController(UsuarioService usuarios, RecuperacionService recuperacion) {
        this.usuarios = usuarios;
        this.recuperacion = recuperacion;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void registro(@RequestBody Registro datos) {
        try {
            usuarios.solicitar(datos);
        } catch (DataIntegrityViolationException e) {
            // Dos altas concurrentes pueden competir por el mismo RUT único.
            if (!(e.getMostSpecificCause() instanceof java.sql.SQLException sql)
                    || (sql.getErrorCode() != 1062 && !"23505".equals(sql.getSQLState()))) throw e;
        }
    }

    @PostMapping("/recuperacion/solicitar")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void solicitar(@RequestBody Solicitud datos) {
        recuperacion.solicitar(datos.rut());
    }

    @PostMapping("/recuperacion/confirmar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmar(@RequestBody Confirmacion datos) {
        recuperacion.confirmar(datos);
    }
}

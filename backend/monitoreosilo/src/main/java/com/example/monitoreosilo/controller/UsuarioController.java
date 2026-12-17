package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.service.UsuarioService;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final AccesoApi acceso;
    private final UsuarioService usuarios;
    public UsuarioController(AccesoApi acceso, UsuarioService usuarios) {
        this.acceso = acceso;
        this.usuarios = usuarios;
    }
    @GetMapping
    public List<Perfil> obtenerTodos() { return List.of(perfil()); }
    @GetMapping("/{id}")
    public Perfil obtenerPorId(@PathVariable Long id) {
        Usuario u = acceso.usuario();
        if (!Objects.equals(u.getId(), id))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes consultar tu usuario");
        return Perfil.de(u);
    }

    @GetMapping("/me")
    public Perfil perfil() { return Perfil.de(acceso.usuario()); }

    @PutMapping("/me")
    public Perfil actualizar(@RequestBody Nombre datos) { return usuarios.renombrar(datos); }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@RequestBody CambioPassword datos) { usuarios.cambiarPassword(datos); }
}

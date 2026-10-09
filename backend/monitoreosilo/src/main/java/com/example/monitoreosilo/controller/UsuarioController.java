package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final AccesoApi acceso;
    public UsuarioController(AccesoApi acceso) { this.acceso = acceso; }
    @GetMapping
    public List<Usuario> obtenerTodos() { return List.of(acceso.usuario()); }
    @GetMapping("/{id}")
    public Usuario obtenerPorId(@PathVariable Long id) {
        Usuario u = acceso.usuario();
        if (!Objects.equals(u.getId(), id))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo puedes consultar tu usuario");
        return u;
    }
    // La app no tiene administración de usuarios: no se exponen escrituras.
}

package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdministradorController {
    private final UsuarioService usuarios;
    private final RecuperacionService recuperacion;

    public AdministradorController(UsuarioService usuarios, RecuperacionService recuperacion) {
        this.usuarios = usuarios;
        this.recuperacion = recuperacion;
    }

    @GetMapping("/usuarios")
    public List<Perfil> listar() { return usuarios.listar(); }

    @GetMapping("/granjas")
    public List<UsuarioService.GranjaAsignable> granjas() { return usuarios.granjasAsignables(); }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Perfil crear(@RequestBody Alta datos) { return usuarios.alta(datos); }

    @PutMapping("/usuarios/{id}")
    public Perfil editar(@PathVariable Long id, @RequestBody Edicion datos) {
        return usuarios.editar(id, datos);
    }

    @PatchMapping("/usuarios/{id}/estado")
    public Perfil estado(@PathVariable Long id, @RequestBody Activacion datos) {
        return usuarios.estado(id, datos);
    }

    @GetMapping("/recuperaciones")
    public List<Perfil> pendientes() { return recuperacion.pendientes(); }

    @PostMapping("/usuarios/{id}/recuperacion")
    public Codigo emitir(@PathVariable Long id, @RequestBody Verificacion datos) {
        return recuperacion.emitir(id, datos);
    }
}

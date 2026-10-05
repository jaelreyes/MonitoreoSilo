package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @GetMapping
    public List<Usuario> obtenerTodos() {
        return usuarioRepository.findAll();
    }

    @GetMapping("/{id}")
    public Usuario obtenerPorId(@PathVariable Long id) {
        return usuarioRepository.findById(id).orElse(null);
    }

    @PostMapping
    public Usuario crear(@RequestBody Usuario nuevoUsuario) {
        if (nuevoUsuario.getPassword() != null) {
            nuevoUsuario.asignarPassword(nuevoUsuario.getPassword());
        }
        return usuarioRepository.save(nuevoUsuario);
    }

    @PutMapping("/{id}")
    public Usuario actualizar(@PathVariable Long id, @RequestBody Usuario datosActualizados) {
        datosActualizados.setId(id);
        return usuarioRepository.save(datosActualizados);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        usuarioRepository.deleteById(id);
    }
}
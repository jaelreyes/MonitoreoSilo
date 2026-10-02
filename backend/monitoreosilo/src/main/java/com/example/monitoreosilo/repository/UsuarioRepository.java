package com.example.monitoreosilo.repository;

import com.example.monitoreosilo.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
}
package com.example.monitoreosilo.repository;

import com.example.monitoreosilo.model.Usuario;
import com.example.monitoreosilo.model.RolUsuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByRut(String rut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findLockedByRut(String rut);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findLockedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Usuario> findByRolOrderById(RolUsuario rol);
}

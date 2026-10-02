package com.example.monitoreosilo.repository;

import com.example.monitoreosilo.model.Silo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SiloRepository extends JpaRepository<Silo, Long> {
    List<Silo> findByIdGranja(Long idGranja);
}
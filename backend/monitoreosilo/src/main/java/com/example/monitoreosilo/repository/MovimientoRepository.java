package com.example.monitoreosilo.repository;

import com.example.monitoreosilo.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {
    List<Movimiento> findByIdSilo(Long idSilo);
}
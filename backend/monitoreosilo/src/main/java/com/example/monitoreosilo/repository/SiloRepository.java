package com.example.monitoreosilo.repository;

import com.example.monitoreosilo.model.Silo;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SiloRepository extends JpaRepository<Silo, Long> {

    List<Silo> findByIdGranja(Long idGranja);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Silo s WHERE s.id = :id")
    Optional<Silo> buscarParaActualizar(@Param("id") Long id);
}
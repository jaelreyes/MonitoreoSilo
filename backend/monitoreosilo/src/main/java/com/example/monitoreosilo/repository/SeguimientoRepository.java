package com.example.monitoreosilo.repository;
import com.example.monitoreosilo.model.SeguimientoSilo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SeguimientoRepository extends JpaRepository<SeguimientoSilo, Long> {
    List<SeguimientoSilo> findByIdSiloOrderByFechaDescIdDesc(Long idSilo);
}

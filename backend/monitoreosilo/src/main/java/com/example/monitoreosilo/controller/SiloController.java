package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Silo;
import com.example.monitoreosilo.repository.SiloRepository;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/silos")
public class SiloController {
    private final SiloRepository silos;
    private final AccesoApi acceso;
    public SiloController(SiloRepository silos, AccesoApi acceso) {
        this.silos = silos; this.acceso = acceso;
    }
    @GetMapping
    public List<Silo> obtenerTodos() {
        return silos.findAll().stream().filter(s -> acceso.puedeVerGranja(s.getIdGranja())).toList();
    }
    @GetMapping("/{id}")
    public Silo obtenerPorId(@PathVariable Long id) { return acceso.exigirSilo(id); }
    @GetMapping("/granja/{idGranja}")
    public List<Silo> obtenerPorGranja(@PathVariable Long idGranja) {
        acceso.exigirGranja(idGranja); return silos.findByIdGranja(idGranja);
    }
}

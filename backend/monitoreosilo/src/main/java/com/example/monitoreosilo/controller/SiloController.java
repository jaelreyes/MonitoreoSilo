package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Silo;
import com.example.monitoreosilo.repository.SiloRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/silos")
public class SiloController {

    @Autowired
    private SiloRepository siloRepository;

    @GetMapping
    public List<Silo> obtenerTodos() {
        return siloRepository.findAll();
    }

    @GetMapping("/{id}")
    public Silo obtenerPorId(@PathVariable Long id) {
        return siloRepository.findById(id).orElse(null);
    }

    // GET /api/silos/granja/1 -> todos los silos de una granja específica
    @GetMapping("/granja/{idGranja}")
    public List<Silo> obtenerPorGranja(@PathVariable Long idGranja) {
        return siloRepository.findByIdGranja(idGranja);
    }

    @PostMapping
    public Silo crear(@RequestBody Silo nuevoSilo) {
        return siloRepository.save(nuevoSilo);
    }

    @PutMapping("/{id}")
    public Silo actualizar(@PathVariable Long id, @RequestBody Silo datosActualizados) {
        datosActualizados.setId(id);
        return siloRepository.save(datosActualizados);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        siloRepository.deleteById(id);
    }
}
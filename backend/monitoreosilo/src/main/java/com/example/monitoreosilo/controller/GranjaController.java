package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Granja;
import com.example.monitoreosilo.repository.GranjaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/granjas")
public class GranjaController {

    @Autowired
    private GranjaRepository granjaRepository;

    // GET /api/granjas -> lista todas las granjas
    @GetMapping
    public List<Granja> obtenerTodas() {
        return granjaRepository.findAll();
    }

    // GET /api/granjas/1 -> obtiene una granja por su id
    @GetMapping("/{id}")
    public Granja obtenerPorId(@PathVariable Long id) {
        return granjaRepository.findById(id).orElse(null);
    }

    // POST /api/granjas -> crea una granja nueva
    @PostMapping
    public Granja crear(@RequestBody Granja nuevaGranja) {
        return granjaRepository.save(nuevaGranja);
    }

    // PUT /api/granjas/1 -> actualiza una granja existente
    @PutMapping("/{id}")
    public Granja actualizar(@PathVariable Long id, @RequestBody Granja datosActualizados) {
        datosActualizados.setId(id);
        return granjaRepository.save(datosActualizados);
    }

    // DELETE /api/granjas/1 -> elimina una granja
    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable Long id) {
        granjaRepository.deleteById(id);
    }
}
package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Movimiento;
import com.example.monitoreosilo.repository.MovimientoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {

    @Autowired
    private MovimientoRepository movimientoRepository;

    @GetMapping
    public List<Movimiento> obtenerTodos() {
        return movimientoRepository.findAll();
    }

    // GET /api/movimientos/silo/1 -> historial de movimientos de un silo
    @GetMapping("/silo/{idSilo}")
    public List<Movimiento> obtenerPorSilo(@PathVariable Long idSilo) {
        return movimientoRepository.findByIdSilo(idSilo);
    }

    @PostMapping
    public Movimiento crear(@RequestBody Movimiento nuevoMovimiento) {
        return movimientoRepository.save(nuevoMovimiento);
    }
}
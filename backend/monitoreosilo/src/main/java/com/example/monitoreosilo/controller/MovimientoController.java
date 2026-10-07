package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Movimiento;
import com.example.monitoreosilo.repository.MovimientoRepository;
import com.example.monitoreosilo.service.MovimientoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {

    private final MovimientoRepository movimientoRepository;
    private final MovimientoService movimientoService;

    public MovimientoController(
            MovimientoRepository movimientoRepository,
            MovimientoService movimientoService
    ) {
        this.movimientoRepository = movimientoRepository;
        this.movimientoService = movimientoService;
    }

    @GetMapping
    public List<Movimiento> obtenerTodos() {
        return movimientoRepository.findAll();
    }

    @GetMapping("/silo/{idSilo}")
    public List<Movimiento> obtenerPorSilo(
            @PathVariable Long idSilo
    ) {
        return movimientoRepository.findByIdSilo(idSilo);
    }

    @PostMapping
    public Movimiento crear(
            @RequestBody Movimiento nuevoMovimiento
    ) {
        return movimientoService.registrar(nuevoMovimiento);
    }
}
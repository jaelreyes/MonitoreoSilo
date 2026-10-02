package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.Alerta;
import com.example.monitoreosilo.repository.AlertaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    @Autowired
    private AlertaRepository alertaRepository;

    @GetMapping
    public List<Alerta> obtenerTodas() {
        return alertaRepository.findAll();
    }

    // GET /api/alertas/no-leidas -> para el supervisor, RF6
    @GetMapping("/no-leidas")
    public List<Alerta> obtenerNoLeidas() {
        return alertaRepository.findByLeidaFalse();
    }

    @PostMapping
    public Alerta crear(@RequestBody Alerta nuevaAlerta) {
        return alertaRepository.save(nuevaAlerta);
    }

    // PUT /api/alertas/1/marcar-leida -> marcar una alerta como revisada
    @PutMapping("/{id}/marcar-leida")
    public Alerta marcarLeida(@PathVariable Long id) {
        Alerta alerta = alertaRepository.findById(id).orElse(null);
        if (alerta != null) {
            alerta.setLeida(true);
            return alertaRepository.save(alerta);
        }
        return null;
    }
}
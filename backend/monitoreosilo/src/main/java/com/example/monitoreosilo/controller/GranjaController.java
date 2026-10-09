package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Granja;
import com.example.monitoreosilo.repository.GranjaRepository;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
@RestController
@RequestMapping("/api/granjas")
public class GranjaController {
    private final GranjaRepository granjas;
    private final AccesoApi acceso;
    public GranjaController(GranjaRepository granjas, AccesoApi acceso) {
        this.granjas = granjas; this.acceso = acceso;
    }
    @GetMapping
    public List<Granja> obtenerTodas() {
        return granjas.findAll().stream().filter(g -> acceso.puedeVerGranja(g.getId())).toList();
    }
    @GetMapping("/{id}")
    public Granja obtenerPorId(@PathVariable Long id) {
        acceso.exigirGranja(id);
        return granjas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La granja no existe"));
    }
}

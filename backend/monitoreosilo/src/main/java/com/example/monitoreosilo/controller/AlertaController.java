package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Alerta;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.stream.Collectors;
@RestController
@RequestMapping("/api/alertas")
public class AlertaController {
    private final AlertaRepository alertas;
    private final SiloRepository silos;
    private final AccesoApi acceso;
    public AlertaController(AlertaRepository alertas, SiloRepository silos, AccesoApi acceso) {
        this.alertas = alertas; this.silos = silos; this.acceso = acceso;
    }
    private List<Alerta> permitidas(List<Alerta> lista) {
        var ids = silos.findAll().stream().filter(s -> acceso.puedeVerGranja(s.getIdGranja()))
                .map(s -> s.getId()).collect(Collectors.toSet());
        return lista.stream().filter(a -> ids.contains(a.getIdSilo())).toList();
    }
    @GetMapping
    public List<Alerta> obtenerTodas() { return permitidas(alertas.findAll()); }
    @GetMapping("/no-leidas")
    public List<Alerta> obtenerNoLeidas() { return permitidas(alertas.findByLeidaFalse()); }
    @PutMapping("/{id}/marcar-leida")
    public Alerta marcarLeida(@PathVariable Long id) {
        acceso.exigirRevisionAlerta();
        Alerta alerta = alertas.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "La alerta no existe"));
        acceso.exigirSilo(alerta.getIdSilo()); alerta.setLeida(true); return alertas.save(alerta);
    }
}

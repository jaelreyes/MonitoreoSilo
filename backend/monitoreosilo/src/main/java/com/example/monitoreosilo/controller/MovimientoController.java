package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.Movimiento;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.service.MovimientoService;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.stream.Collectors;
@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {
    private final MovimientoRepository movimientos;
    private final MovimientoService servicio;
    private final SiloRepository silos;
    private final AccesoApi acceso;
    public MovimientoController(MovimientoRepository movimientos, MovimientoService servicio,
                                SiloRepository silos, AccesoApi acceso) {
        this.movimientos = movimientos; this.servicio = servicio;
        this.silos = silos; this.acceso = acceso;
    }
    @GetMapping
    public List<Movimiento> obtenerTodos() {
        var ids = silos.findAll().stream().filter(s -> acceso.puedeVerGranja(s.getIdGranja()))
                .map(s -> s.getId()).collect(Collectors.toSet());
        return movimientos.findAll().stream().filter(m -> ids.contains(m.getIdSilo())).toList();
    }
    @GetMapping("/silo/{idSilo}")
    public List<Movimiento> obtenerPorSilo(@PathVariable Long idSilo) {
        acceso.exigirSilo(idSilo); return movimientos.findByIdSilo(idSilo);
    }
    @PostMapping
    public Movimiento crear(@RequestBody Movimiento datos) {
        acceso.exigirOperario(); Long idUsuario = acceso.usuario().getId();
        if (datos.getIdUsuario() != null && !Objects.equals(datos.getIdUsuario(), idUsuario))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes registrar por otro usuario");
        acceso.exigirSilo(datos.getIdSilo()); datos.setIdUsuario(idUsuario);
        return servicio.registrar(datos);
    }
}

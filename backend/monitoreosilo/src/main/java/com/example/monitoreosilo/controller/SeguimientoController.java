package com.example.monitoreosilo.controller;
import com.example.monitoreosilo.model.SeguimientoSilo;
import com.example.monitoreosilo.repository.SeguimientoRepository;
import com.example.monitoreosilo.seguridad.AccesoApi;
import com.example.monitoreosilo.service.SeguimientoService;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
@RestController
@RequestMapping("/api/seguimientos")
public class SeguimientoController {
    private final SeguimientoRepository repository;
    private final SeguimientoService service;
    private final AccesoApi acceso;
    public SeguimientoController(SeguimientoRepository repository, SeguimientoService service, AccesoApi acceso) {
        this.repository = repository; this.service = service; this.acceso = acceso;
    }
    public record Crear(Long idSilo, SeguimientoSilo.Tipo tipo, String descripcion, LocalDateTime fechaProgramada, Double cantidadProgramada) {}
    public record Cerrar(String respuesta) {}
    @GetMapping("/silo/{idSilo}")
    public List<SeguimientoSilo> listar(@PathVariable Long idSilo) {
        acceso.exigirSilo(idSilo); return repository.findByIdSiloOrderByFechaDescIdDesc(idSilo);
    }
    @PostMapping
    public SeguimientoSilo crear(@RequestBody Crear datos) {
        return service.crear(datos.idSilo(), datos.tipo(), datos.descripcion(), datos.fechaProgramada(), datos.cantidadProgramada());
    }
    @PutMapping("/{id}/cerrar")
    public SeguimientoSilo cerrar(@PathVariable Long id, @RequestBody Cerrar datos) {
        return service.cerrar(id, datos.respuesta());
    }
}


package com.example.monitoreosilo.controller;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.AccesoApi;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/silos")
public class SiloController {

    private final SiloRepository silos;
    private final GranjaRepository granjas;
    private final MovimientoRepository movimientos;
    private final AlertaRepository alertas;
    private final SeguimientoRepository seguimientos;
    private final AccesoApi acceso;

    public SiloController(
            SiloRepository silos,
            GranjaRepository granjas,
            MovimientoRepository movimientos,
            AlertaRepository alertas,
            SeguimientoRepository seguimientos,
            AccesoApi acceso
    ) {
        this.silos = silos;
        this.granjas = granjas;
        this.movimientos = movimientos;
        this.alertas = alertas;
        this.seguimientos = seguimientos;
        this.acceso = acceso;
    }

    // GET: listar silos
    @GetMapping
    public List<Silo> obtenerTodos() {
        return silos.findAll()
                .stream()
                .filter(s -> acceso.puedeVerGranja(s.getIdGranja()))
                .toList();
    }

    // GET: obtener silo por ID
    @GetMapping("/{id}")
    public Silo obtenerPorId(@PathVariable Long id) {
        return acceso.exigirSilo(id);
    }

    // GET: listar silos de una granja
    @GetMapping("/granja/{idGranja}")
    public List<Silo> obtenerPorGranja(
            @PathVariable Long idGranja
    ) {
        acceso.exigirGranja(idGranja);
        return silos.findByIdGranja(idGranja);
    }

    // POST: crear silo (solo JEFATURA)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Silo crear(@RequestBody Silo datos) {
        acceso.exigirJefatura();

        validarDatos(datos);

        if (!granjas.existsById(datos.getIdGranja())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La granja no existe"
            );
        }

        Silo nuevo = new Silo();
        nuevo.setIdGranja(datos.getIdGranja());
        nuevo.setCodigo(datos.getCodigo().trim());
        nuevo.setTipoAlimento(
                normalizarAlimento(datos.getTipoAlimento())
        );
        nuevo.setCapacidadTotal(datos.getCapacidadTotal());
        nuevo.setNivelActual(datos.getNivelActual());
        nuevo.setEstadoSilo(
                PoliticaNivel.calcular(
                        datos.getNivelActual(),
                        datos.getCapacidadTotal()
                )
        );
        nuevo.setFechaActualizacion(LocalDateTime.now());

        return silos.save(nuevo);
    }

    // PUT: editar datos del silo (solo JEFATURA)
    @PutMapping("/{id}")
    public Silo actualizar(
            @PathVariable Long id,
            @RequestBody Silo datos
    ) {
        acceso.exigirJefatura();

        Silo existente = silos.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El silo no existe"
                )
        );

        if (datos == null
                || datos.getCodigo() == null
                || datos.getCodigo().isBlank()
                || !Double.isFinite(datos.getCapacidadTotal())
                || datos.getCapacidadTotal() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Código y capacidad deben ser válidos"
            );
        }

        if (datos.getCapacidadTotal()
                < existente.getNivelActual()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La capacidad no puede ser menor al nivel actual"
            );
        }

        // No cambiamos granja ni nivel mediante esta edición.
        // Los movimientos siguen controlando el nivel del silo.
        existente.setCodigo(datos.getCodigo().trim());
        existente.setTipoAlimento(
                normalizarAlimento(datos.getTipoAlimento())
        );
        existente.setCapacidadTotal(datos.getCapacidadTotal());

        existente.setEstadoSilo(
                PoliticaNivel.calcular(
                        existente.getNivelActual(),
                        existente.getCapacidadTotal()
                )
        );
        existente.setFechaActualizacion(LocalDateTime.now());

        return silos.save(existente);
    }

    // DELETE: eliminar silo sin historial asociado
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        acceso.exigirJefatura();

        Silo existente = silos.findById(id).orElseThrow(() ->
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El silo no existe"
                )
        );

        boolean tieneMovimientos =
                !movimientos.findByIdSilo(id).isEmpty();

        boolean tieneSeguimientos =
                !seguimientos
                        .findByIdSiloOrderByFechaDescIdDesc(id)
                        .isEmpty();

        boolean tieneAlertas = alertas.findAll()
                .stream()
                .anyMatch(a -> id.equals(a.getIdSilo()));

        if (tieneMovimientos
                || tieneSeguimientos
                || tieneAlertas) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se puede eliminar un silo con historial"
            );
        }

        silos.delete(existente);
    }

    // Validaciones para crear un silo
    private void validarDatos(Silo datos) {
        if (datos == null
                || datos.getIdGranja() == null
                || datos.getCodigo() == null
                || datos.getCodigo().isBlank()
                || !Double.isFinite(datos.getCapacidadTotal())
                || datos.getCapacidadTotal() <= 0
                || !Double.isFinite(datos.getNivelActual())
                || datos.getNivelActual() < 0
                || datos.getNivelActual()
                > datos.getCapacidadTotal()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Revisa la granja, código, capacidad y nivel"
            );
        }
    }

    private String normalizarAlimento(String alimento) {
        if (alimento == null || alimento.isBlank()) {
            return "No informado";
        }
        return alimento.trim();
    }
}

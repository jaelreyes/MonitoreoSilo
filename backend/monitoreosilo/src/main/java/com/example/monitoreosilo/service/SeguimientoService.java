package com.example.monitoreosilo.service;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;

@Service
public class SeguimientoService {
    private final SeguimientoRepository seguimientos;
    private final SiloRepository silos;
    private final AccesoApi acceso;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    public SeguimientoService(SeguimientoRepository seguimientos, SiloRepository silos, AccesoApi acceso) {
        this.seguimientos = seguimientos; this.silos = silos; this.acceso = acceso;
    }
    public static String texto(String valor) {
        if (valor == null || valor.isBlank() || valor.trim().length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ingresa una descripción de 1 a 500 caracteres");
        return valor.trim();
    }
    @Transactional
    public SeguimientoSilo crear(Long idSilo, SeguimientoSilo.Tipo tipo, String descripcion, LocalDateTime fechaProgramada, Double cantidadProgramada) {
        if (tipo == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona el tipo de seguimiento");
        Silo silo = acceso.exigirSilo(idSilo);
        if (tipo == SeguimientoSilo.Tipo.REPOSICION) {
            acceso.exigirSupervisor();
            if (cantidadProgramada == null || !Double.isFinite(cantidadProgramada) || cantidadProgramada <= 0)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica cuántos kilos se van a reponer");
            if (cantidadProgramada > silo.getCapacidadTotal())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad programada supera la capacidad total del silo");
            if (fechaProgramada == null || fechaProgramada.isBefore(LocalDateTime.now()))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica una fecha futura para la reposición");
        } else acceso.exigirReporteIncidencia();
        SeguimientoSilo caso = new SeguimientoSilo();
        caso.setIdSilo(idSilo); caso.setTipo(tipo); caso.setDescripcion(texto(descripcion));
        caso.setIdUsuario(acceso.usuario().getId());
        caso.setEstado(tipo == SeguimientoSilo.Tipo.REPOSICION ? SeguimientoSilo.Estado.PROGRAMADA : SeguimientoSilo.Estado.PENDIENTE);
        caso.setFecha(LocalDateTime.now()); caso.setFechaActualizacion(caso.getFecha());
        if (tipo == SeguimientoSilo.Tipo.REPOSICION) {
            caso.setIdResponsable(acceso.usuario().getId()); caso.setFechaProgramada(fechaProgramada);
            caso.setCantidadProgramada(cantidadProgramada); caso.setCantidadRecibida(0.0);
        }
        return seguimientos.save(caso);
    }
    @Transactional
    public SeguimientoSilo cerrar(Long id, String respuesta) {
        acceso.exigirSupervisor();
        var existente = seguimientos.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El seguimiento no existe"));
        acceso.exigirSilo(existente.getIdSilo());
        // Mismo orden de bloqueo que al registrar cargas: primero silo, después seguimiento.
        silos.buscarParaActualizar(existente.getIdSilo()).orElseThrow();
        entityManager.refresh(existente);
        var caso = existente;
        if (caso.getEstado() != SeguimientoSilo.Estado.PENDIENTE && caso.getEstado() != SeguimientoSilo.Estado.PROGRAMADA)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El seguimiento ya está cerrado");
        caso.setRespuesta(texto(respuesta)); caso.setIdResponsable(acceso.usuario().getId());
        caso.setEstado(caso.getTipo() == SeguimientoSilo.Tipo.INCIDENCIA ? SeguimientoSilo.Estado.RESUELTA : SeguimientoSilo.Estado.CANCELADA);
        caso.setFechaActualizacion(LocalDateTime.now());
        return seguimientos.save(caso);
    }
}

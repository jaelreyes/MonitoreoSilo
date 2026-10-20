package com.example.monitoreosilo.service;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class MovimientoService {

    private final MovimientoRepository movimientoRepository;
    private final com.example.monitoreosilo.seguridad.AccesoApi acceso;
    private final SeguimientoRepository seguimientos;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager entityManager;
    private final SiloRepository siloRepository;
    private final UsuarioRepository usuarioRepository;
    private final AlertaRepository alertaRepository;

    public MovimientoService(
            MovimientoRepository movimientoRepository,
            SiloRepository siloRepository,
            UsuarioRepository usuarioRepository,
            AlertaRepository alertaRepository,
            com.example.monitoreosilo.seguridad.AccesoApi acceso,
            SeguimientoRepository seguimientos
    ) {
        this.movimientoRepository = movimientoRepository;
        this.acceso = acceso; this.seguimientos = seguimientos;
        this.siloRepository = siloRepository;
        this.usuarioRepository = usuarioRepository;
        this.alertaRepository = alertaRepository;
    }

    @Transactional
    public Movimiento registrar(Movimiento datos) {

        if (datos == null
                || datos.getIdSilo() == null
                || datos.getIdUsuario() == null
                || datos.getTipoMovimiento() == null) {
            throw error(
                    "Debes indicar silo, usuario y tipo de movimiento"
            );
        }

        acceso.exigirOperario(); acceso.exigirSilo(datos.getIdSilo());
        if (!java.util.Objects.equals(datos.getIdUsuario(), acceso.usuario().getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puedes registrar por otro usuario");
        String observaciones = datos.getObservaciones() == null ? "" : datos.getObservaciones().trim();
        if (observaciones.length() > 500) throw error("Las observaciones admiten hasta 500 caracteres");
        Double cantidad = datos.getCantidad();

        if (cantidad == null
                || !Double.isFinite(cantidad)
                || cantidad <= 0) {
            throw error(
                    "La cantidad debe ser un número mayor a cero"
            );
        }

        if (!usuarioRepository.existsById(datos.getIdUsuario())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El usuario no existe"
            );
        }

        Silo silo = siloRepository
                .buscarParaActualizar(datos.getIdSilo())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El silo no existe"
                ));

        entityManager.refresh(silo, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
        Double capacidadDato = silo.getCapacidadTotal();
        Double nivelDato = silo.getNivelActual();

        if (capacidadDato == null
                || nivelDato == null
                || !Double.isFinite(capacidadDato)
                || capacidadDato <= 0
                || !Double.isFinite(nivelDato)
                || nivelDato < 0
                || nivelDato > capacidadDato) {
            throw error(
                    "El silo tiene una capacidad o nivel inválido"
            );
        }

        double capacidad = capacidadDato;
        double nivelAnterior = nivelDato;
        double nivelPosterior;

        if (datos.getTipoMovimiento() == TipoMovimiento.CARGA) {
            if (cantidad > capacidad - nivelAnterior) {
                throw error(
                        "La carga supera la capacidad disponible"
                );
            }

            nivelPosterior = nivelAnterior + cantidad;
        } else {
            if (cantidad > nivelAnterior) {
                throw error(
                        "No hay suficiente alimento para este movimiento"
                );
            }

            nivelPosterior = nivelAnterior - cantidad;
        }

        SeguimientoSilo reposicion = null;
        RecepcionReposicion.Resultado recepcion = null;
        if (datos.getIdReposicion() != null) {
            reposicion = seguimientos.findById(datos.getIdReposicion()).orElseThrow(() -> error("La reposición no existe"));
            if (datos.getTipoMovimiento() != TipoMovimiento.CARGA
                    || reposicion.getTipo() != SeguimientoSilo.Tipo.REPOSICION
                    || !java.util.Objects.equals(reposicion.getIdSilo(), silo.getId())
                    || reposicion.getEstado() != SeguimientoSilo.Estado.PROGRAMADA)
                throw error("Selecciona una reposición programada de este silo y registra una carga");
            try {
                recepcion = RecepcionReposicion.calcular(reposicion.getCantidadProgramada(), reposicion.getCantidadRecibida(), cantidad);
            } catch (IllegalArgumentException e) { throw error(e.getMessage()); }
        }
        LocalDateTime ahora = LocalDateTime.now();
        EstadoSilo estadoAnterior = silo.getEstadoSilo();

        double porcentaje = (nivelPosterior / capacidad) * 100;
        EstadoSilo nuevoEstado = PoliticaNivel.calcular(porcentaje);

        silo.setNivelActual(nivelPosterior);
        silo.setEstadoSilo(nuevoEstado);
        silo.setFechaActualizacion(ahora);

        siloRepository.save(silo);

        Movimiento movimiento = new Movimiento();
        movimiento.setIdSilo(silo.getId());
        movimiento.setIdUsuario(datos.getIdUsuario());
        movimiento.setTipoMovimiento(datos.getTipoMovimiento());
        movimiento.setCantidad(cantidad);
        movimiento.setFecha(ahora);
        movimiento.setObservaciones(observaciones);
        movimiento.setIdReposicion(datos.getIdReposicion());

        // Los niveles se calculan en el servidor.
        movimiento.setNivelAnterior(nivelAnterior);
        movimiento.setNivelPosterior(nivelPosterior);

        Movimiento guardado =
                movimientoRepository.save(movimiento);

        if (reposicion != null) {
            reposicion.setCantidadRecibida(recepcion.recibida());
            reposicion.setEstado(recepcion.completa() ? SeguimientoSilo.Estado.COMPLETADA : SeguimientoSilo.Estado.PROGRAMADA);
            // Se conserva la última carga; todas las cargas mantienen idReposicion en su propio registro.
            reposicion.setIdMovimiento(guardado.getId());
            reposicion.setRespuesta(recepcion.completa() ? "Recepción completa" : "Recepción parcial; falta recibir alimento");
            reposicion.setFechaActualizacion(ahora);
            seguimientos.save(reposicion);
        }
        if (nuevoEstado != estadoAnterior) {
            Alerta alerta = new Alerta();
            alerta.setIdSilo(silo.getId());
            alerta.setTipo(nuevoEstado);
            alerta.setFecha(ahora);
            alerta.setLeida(false);

            String mensaje;

            if (nuevoEstado == EstadoSilo.NORMAL) {
                mensaje = "Silo " + silo.getCodigo()
                        + " recuperó su nivel normal: "
                        + Math.round(porcentaje)
                        + "% de capacidad.";
            } else {
                String recomendacion =
                        nuevoEstado == EstadoSilo.CRITICO
                                ? "Reposición urgente."
                                : "Programar reposición.";

                mensaje = "Silo " + silo.getCodigo()
                        + " al " + Math.round(porcentaje)
                        + "% de capacidad. "
                        + recomendacion;
            }

            alerta.setMensaje(mensaje);
            alertaRepository.save(alerta);
        }

        return guardado;
    }

    private ResponseStatusException error(String mensaje) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                mensaje
        );
    }
}
package com.example.monitoreosilo.config;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Carga datos ficticios de demostración solo si las tablas están vacías.
 * Contraseña de todos los usuarios de prueba: 1234
 */
@Component
public class CargadorDatosDemo implements CommandLineRunner {

    private static final String PASSWORD_DEMO = "1234";

    @Autowired
    private GranjaRepository granjaRepository;

    @Autowired
    private SiloRepository siloRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MovimientoRepository movimientoRepository;

    @Autowired
    private AlertaRepository alertaRepository;

    @Override
    public void run(String... args) {
        if (granjaRepository.count() > 0) {
            System.out.println("[Demo] Ya hay datos cargados, no se hace nada.");
            return;
        }

        System.out.println("[Demo] Cargando datos ficticios...");

        Granja melipilla = granjaRepository.save(construirGranja("Granja Melipilla", "Melipilla, Región Metropolitana"));
        Granja rancagua = granjaRepository.save(construirGranja("Granja Rancagua", "Rancagua, Región de O'Higgins"));

        LocalDateTime ahora = LocalDateTime.now();

        List<Silo> silos = List.of(
                siloRepository.save(construirSilo(melipilla, "SIL-MEL-01", 30_000, 25_500, ahora)),
                siloRepository.save(construirSilo(melipilla, "SIL-MEL-02", 20_000, 6_400, ahora)),
                siloRepository.save(construirSilo(rancagua, "SIL-RAN-01", 40_000, 33_000, ahora)),
                siloRepository.save(construirSilo(rancagua, "SIL-RAN-02", 18_000, 2_100, ahora))
        );

        Usuario operario = crearUsuario("11111111-1", "Carla Operario", RolUsuario.OPERARIO, melipilla.getId());
        Usuario supervisor = crearUsuario("22222222-2", "Diego Supervisor", RolUsuario.SUPERVISOR, melipilla.getId());
        Usuario jefatura = crearUsuario("33333333-3", "Javiera Jefatura", RolUsuario.JEFATURA, rancagua.getId());

        movimientoRepository.save(construirMovimiento(silos.get(0).getId(), TipoMovimiento.CARGA, 8_000, ahora.minusDays(1), supervisor.getId()));
        movimientoRepository.save(construirMovimiento(silos.get(1).getId(), TipoMovimiento.CONSUMO, 1_800, ahora.minusHours(3), operario.getId()));
        movimientoRepository.save(construirMovimiento(silos.get(2).getId(), TipoMovimiento.CARGA, 12_000, ahora.minusDays(2), supervisor.getId()));
        movimientoRepository.save(construirMovimiento(silos.get(3).getId(), TipoMovimiento.DESCARGA, 900, ahora.minusHours(1), supervisor.getId()));

        alertaRepository.save(alertaSegunNivel(silos.get(1), ahora.minusHours(3)));
        alertaRepository.save(alertaSegunNivel(silos.get(3), ahora.minusHours(2)));

        System.out.println("[Demo] Datos cargados. Usuarios de prueba (password " + PASSWORD_DEMO + "):");
        System.out.println("   Operario (RUT " + operario.getRut() + "): " + operario.getNombre());
        System.out.println("   Supervisor (RUT " + supervisor.getRut() + "): " + supervisor.getNombre());
        System.out.println("   Jefatura (RUT " + jefatura.getRut() + "): " + jefatura.getNombre());
    }

    private Granja construirGranja(String nombre, String ubicacion) {
        Granja granja = new Granja();
        granja.setNombre(nombre);
        granja.setUbicacion(ubicacion);
        return granja;
    }

    private Usuario crearUsuario(String rut, String nombre, RolUsuario rol, Long idGranja) {
        Usuario usuario = new Usuario();
        usuario.setRut(rut);
        usuario.setNombre(nombre);
        usuario.setRol(rol);
        usuario.setIdGranja(idGranja);
        usuario.asignarPassword(PASSWORD_DEMO);
        return usuarioRepository.save(usuario);
    }

    private Silo construirSilo(Granja granja, String codigo, double capacidad, double nivel, LocalDateTime fecha) {
        Silo silo = new Silo();
        silo.setIdGranja(granja.getId());
        silo.setCodigo(codigo);
        silo.setCapacidadTotal(capacidad);
        silo.setNivelActual(nivel);
        silo.setEstadoSilo(estadoSegunPorcentaje(silo.getPorcentajeDisponible()));
        silo.setFechaActualizacion(fecha);
        return silo;
    }

    private Movimiento construirMovimiento(Long idSilo, TipoMovimiento tipo, double cantidad,
                                           LocalDateTime fecha, Long idUsuario) {
        Movimiento movimiento = new Movimiento();
        movimiento.setIdSilo(idSilo);
        movimiento.setTipoMovimiento(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setFecha(fecha);
        movimiento.setIdUsuario(idUsuario);
        return movimiento;
    }

    private Alerta alertaSegunNivel(Silo silo, LocalDateTime fecha) {
        double porcentaje = silo.getPorcentajeDisponible();
        EstadoSilo estado = silo.getEstadoSilo();

        Alerta alerta = new Alerta();
        alerta.setIdSilo(silo.getId());
        alerta.setTipo(estado);
        alerta.setMensaje(mensajeSegunEstado(silo.getCodigo(), porcentaje, estado));
        alerta.setFecha(fecha);
        alerta.setLeida(false);
        return alerta;
    }

    private String mensajeSegunEstado(String codigo, double porcentaje, EstadoSilo estado) {
        long pct = Math.round(porcentaje);
        return switch (estado) {
            case CRITICO -> "Silo " + codigo + " en " + pct + "% de su capacidad. Riesgo de desabastecimiento.";
            case ADVERTENCIA -> "Silo " + codigo + " en " + pct + "% de su capacidad. Programar reposición.";
            case NORMAL -> "Silo " + codigo + " estable en " + pct + "% de su capacidad.";
        };
    }

    private EstadoSilo estadoSegunPorcentaje(double porcentaje) {
        if (porcentaje < 20) return EstadoSilo.CRITICO;
        if (porcentaje < 40) return EstadoSilo.ADVERTENCIA;
        return EstadoSilo.NORMAL;
    }
}
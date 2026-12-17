package com.example.monitoreosilo.config;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

/** Demo académica incremental: no borra niveles, usuarios ni históricos existentes. */
@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class CargadorDatosDemo implements CommandLineRunner {
    @org.springframework.beans.factory.annotation.Value("${APP_DEMO_PASSWORD}")
    private String claveDemo;
    private final GranjaRepository granjas;
    private final SiloRepository silos;
    private final UsuarioRepository usuarios;
    private final MovimientoRepository movimientos;
    private final AlertaRepository alertas;
    public CargadorDatosDemo(GranjaRepository granjas, SiloRepository silos, UsuarioRepository usuarios,
                             MovimientoRepository movimientos, AlertaRepository alertas) {
        this.granjas = granjas; this.silos = silos; this.usuarios = usuarios;
        this.movimientos = movimientos; this.alertas = alertas;
    }
    @Override @Transactional
    public void run(String... args) {
        String[] nombres = {"Granja Melipilla", "Granja Rancagua", "Granja Talca"};
        String[] ubicaciones = {"Melipilla, Región Metropolitana", "Rancagua, Región de O'Higgins", "Talca, Región del Maule"};
        String[] prefijos = {"MEL", "RAN", "TAL"};
        String[] ruts = {"11111111-1", "44444444-4", "55555555-5"};
        double[] niveles = {0.75, 0.25, 0.15, 0.30};
        Long primeraGranja = null;
        for (int g = 0; g < 3; g++) {
            final int indice = g;
            Granja granja = granjas.findAll().stream().filter(x -> nombres[indice].equals(x.getNombre()))
                    .findFirst().orElseGet(() -> {
                        Granja nueva = new Granja(); nueva.setNombre(nombres[indice]);
                        nueva.setUbicacion(ubicaciones[indice]); return granjas.save(nueva);
                    });
            if (primeraGranja == null) primeraGranja = granja.getId();
            Usuario operario = usuario(ruts[g], "Operario " + prefijos[g], RolUsuario.OPERARIO, granja.getId());
            for (int n = 1; n <= 4; n++) {
                String codigo = "SIL-" + prefijos[g] + "-0" + n;
                if (silos.findByIdGranja(granja.getId()).stream().anyMatch(x -> codigo.equals(x.getCodigo()))) continue;
                Silo silo = new Silo(); silo.setIdGranja(granja.getId()); silo.setCodigo(codigo);
                silo.setCapacidadTotal(20000); silo.setNivelActual(20000 * niveles[n-1]);
                silo.setTipoAlimento(n % 2 == 0 ? "Alimento de engorda" : "Alimento de crecimiento");
                silo.setFechaActualizacion(LocalDateTime.now());
                silo.setEstadoSilo(PoliticaNivel.calcular(silo.getNivelActual(), silo.getCapacidadTotal())); silos.save(silo);
                // Siete días completos. Niveles consecutivos terminan en el nivel actual del silo.
                double nivel = silo.getNivelActual() + 7 * 100;
                for (int d = 7; d >= 1; d--) {
                    Movimiento m = new Movimiento(); m.setIdSilo(silo.getId()); m.setIdUsuario(operario.getId());
                    m.setTipoMovimiento(TipoMovimiento.CONSUMO); m.setCantidad(100.0);
                    m.setFecha(LocalDateTime.now().toLocalDate().minusDays(d).atTime(18,0));
                    m.setNivelAnterior(nivel); nivel -= 100; m.setNivelPosterior(nivel);
                    m.setObservaciones("Registro de consumo"); movimientos.save(m);
                }
                if (silo.getEstadoSilo() != EstadoSilo.NORMAL) {
                    Alerta a = new Alerta(); a.setIdSilo(silo.getId()); a.setTipo(silo.getEstadoSilo());
                    a.setLeida(false); a.setFecha(LocalDateTime.now());
                    a.setMensaje("Nivel inicial del silo " + codigo + " al " + Math.round(silo.getPorcentajeDisponible()) + "%");
                    alertas.save(a);
                }
            }
        }
        usuario("22222222-2", "Diego Supervisor", RolUsuario.SUPERVISOR, primeraGranja);
        usuario("33333333-3", "Javiera Jefatura", RolUsuario.JEFATURA, primeraGranja);
        // Nueva referencia del docente. No se altera la fecha de medición ni las alertas históricas.
        for (Silo s : silos.findAll()) {
            if (s.getTipoAlimento() == null || s.getTipoAlimento().isBlank() || s.getTipoAlimento().equals("No informado"))
                s.setTipoAlimento("Alimento balanceado");
            s.setEstadoSilo(PoliticaNivel.calcular(s.getNivelActual(), s.getCapacidadTotal())); silos.save(s);
        }
    }
    private Usuario usuario(String rut, String nombre, RolUsuario rol, Long idGranja) {
        return usuarios.findByRut(rut).orElseGet(() -> {
            Usuario u = new Usuario(); u.setRut(rut); u.setNombre(nombre); u.setRol(rol);
            u.setIdGranja(idGranja); u.asignarPassword(claveDemo); return usuarios.save(u);
        });
    }
}

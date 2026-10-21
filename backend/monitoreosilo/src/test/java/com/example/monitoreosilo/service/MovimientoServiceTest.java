package com.example.monitoreosilo.service;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.AccesoApi;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MovimientoServiceTest {
    private MovimientoRepository movimientos;
    private SiloRepository silos;
    private AlertaRepository alertas;
    private SeguimientoRepository seguimientos;
    private MovimientoService service;
    private Silo silo;
    @BeforeEach void preparar() {
        movimientos = mock(MovimientoRepository.class); silos = mock(SiloRepository.class);
        alertas = mock(AlertaRepository.class); seguimientos = mock(SeguimientoRepository.class);
        UsuarioRepository usuarios = mock(UsuarioRepository.class); AccesoApi acceso = mock(AccesoApi.class);
        Usuario u = new Usuario(); u.setId(1L); u.setRol(RolUsuario.OPERARIO); u.setIdGranja(10L);
        when(acceso.usuario()).thenReturn(u); when(usuarios.existsById(1L)).thenReturn(true);
        silo = new Silo(); silo.setId(2L); silo.setIdGranja(10L); silo.setCodigo("SIL-TEST");
        silo.setCapacidadTotal(1000); silo.setNivelActual(500); silo.setEstadoSilo(EstadoSilo.NORMAL);
        when(silos.buscarParaActualizar(2L)).thenReturn(Optional.of(silo));
        when(movimientos.save(any())).thenAnswer(i -> { Movimiento m = i.getArgument(0); m.setId(99L); return m; });
        service = new MovimientoService(movimientos, silos, usuarios, alertas, acceso, seguimientos);
        ReflectionTestUtils.setField(service, "entityManager", mock(EntityManager.class));
    }
    private Movimiento datos(TipoMovimiento tipo, double cantidad) {
        Movimiento m = new Movimiento(); m.setIdSilo(2L); m.setIdUsuario(1L); m.setTipoMovimiento(tipo); m.setCantidad(cantidad); return m;
    }
    @Test void rechazaSalidaExcesivaSinGuardar() {
        assertThrows(ResponseStatusException.class, () -> service.registrar(datos(TipoMovimiento.DESCARGA, 501)));
        assertEquals(500.0, silo.getNivelActual()); verify(movimientos, never()).save(any()); verify(silos, never()).save(any());
    }
    @Test void rechazaCargaExcesivaSinGuardar() {
        assertThrows(ResponseStatusException.class, () -> service.registrar(datos(TipoMovimiento.CARGA, 501)));
        verify(movimientos, never()).save(any());
    }
    @Test void guardaObservacionYConfirmaUnaReposicion() {
        SeguimientoSilo r = new SeguimientoSilo(); r.setId(8L); r.setIdSilo(2L);
        r.setTipo(SeguimientoSilo.Tipo.REPOSICION); r.setEstado(SeguimientoSilo.Estado.PROGRAMADA);
        r.setCantidadProgramada(100.0); r.setCantidadRecibida(0.0);
        when(seguimientos.findById(8L)).thenReturn(Optional.of(r));
        Movimiento datos = datos(TipoMovimiento.CARGA, 100); datos.setIdReposicion(8L); datos.setObservaciones("  Entrega recibida  ");
        Movimiento guardado = service.registrar(datos);
        assertEquals("Entrega recibida", guardado.getObservaciones());
        assertEquals(500.0, guardado.getNivelAnterior()); assertEquals(600.0, guardado.getNivelPosterior());
        assertEquals(SeguimientoSilo.Estado.COMPLETADA, r.getEstado()); assertEquals(99L, r.getIdMovimiento());
        assertThrows(ResponseStatusException.class, () -> service.registrar(datos));
        verify(movimientos, times(1)).save(any());
    }
    @Test void recepcionParcialNoCompletaLaEntrega() {
        SeguimientoSilo r = new SeguimientoSilo(); r.setId(8L); r.setIdSilo(2L);
        r.setTipo(SeguimientoSilo.Tipo.REPOSICION); r.setEstado(SeguimientoSilo.Estado.PROGRAMADA);
        r.setCantidadProgramada(300.0); r.setCantidadRecibida(0.0);
        when(seguimientos.findById(8L)).thenReturn(Optional.of(r));
        Movimiento datos = datos(TipoMovimiento.CARGA, 100); datos.setIdReposicion(8L);
        service.registrar(datos);
        assertEquals(100.0, r.getCantidadRecibida()); assertEquals(SeguimientoSilo.Estado.PROGRAMADA, r.getEstado());
    }
    @Test void excederLoPendienteNoCambiaElSilo() {
        SeguimientoSilo r = new SeguimientoSilo(); r.setIdSilo(2L); r.setTipo(SeguimientoSilo.Tipo.REPOSICION);
        r.setEstado(SeguimientoSilo.Estado.PROGRAMADA); r.setCantidadProgramada(100.0); r.setCantidadRecibida(90.0);
        when(seguimientos.findById(8L)).thenReturn(Optional.of(r));
        Movimiento datos = datos(TipoMovimiento.CARGA, 11); datos.setIdReposicion(8L);
        assertThrows(ResponseStatusException.class, () -> service.registrar(datos));
        assertEquals(500.0, silo.getNivelActual()); verify(movimientos, never()).save(any());
    }
    @Test void unaDescargaNoConfirmaReposicion() {
        SeguimientoSilo r = new SeguimientoSilo(); r.setIdSilo(2L); r.setTipo(SeguimientoSilo.Tipo.REPOSICION);
        r.setEstado(SeguimientoSilo.Estado.PROGRAMADA); when(seguimientos.findById(8L)).thenReturn(Optional.of(r));
        Movimiento datos = datos(TipoMovimiento.DESCARGA, 100); datos.setIdReposicion(8L);
        assertThrows(ResponseStatusException.class, () -> service.registrar(datos)); verify(movimientos, never()).save(any());
    }
    @Test void treintaPorCientoEsAdvertenciaYCreaAlerta() {
        service.registrar(datos(TipoMovimiento.CONSUMO, 200));
        assertEquals(EstadoSilo.ADVERTENCIA, silo.getEstadoSilo()); verify(alertas).save(any());
    }
    @Test void cargaDecimalPuedeLlenarExactamenteElSilo() {
        silo.setCapacidadTotal(0.3); silo.setNivelActual(0.1);
        var guardado = service.registrar(datos(TipoMovimiento.CARGA, 0.2));
        assertEquals(0.3, silo.getNivelActual());
        assertEquals(0.1, guardado.getNivelAnterior());
        assertEquals(0.3, guardado.getNivelPosterior());
    }
    @Test void consumoDecimalNoDejaUnRestoArtificial() {
        silo.setNivelActual(0.3);
        service.registrar(datos(TipoMovimiento.CONSUMO, 0.1));
        assertEquals(0.2, silo.getNivelActual());
        service.registrar(datos(TipoMovimiento.DESCARGA, 0.2));
        assertEquals(0.0, silo.getNivelActual());
    }
    @Test void veintePorCientoConDecimalesEsAdvertencia() {
        silo.setCapacidadTotal(1.5); silo.setNivelActual(0.4);
        service.registrar(datos(TipoMovimiento.CONSUMO, 0.1));
        assertEquals(0.3, silo.getNivelActual());
        assertEquals(EstadoSilo.ADVERTENCIA, silo.getEstadoSilo());
    }
}

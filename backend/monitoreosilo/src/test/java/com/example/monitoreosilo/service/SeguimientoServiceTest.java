package com.example.monitoreosilo.service;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.AccesoApi;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class SeguimientoServiceTest {
    private SeguimientoRepository repository;
    private AccesoApi acceso;
    private SeguimientoService service;
    @BeforeEach void preparar() {
        repository = mock(SeguimientoRepository.class); acceso = mock(AccesoApi.class);
        Usuario u = new Usuario(); u.setId(4L); when(acceso.usuario()).thenReturn(u);
        Silo silo = new Silo(); silo.setCapacidadTotal(2000); when(acceso.exigirSilo(1L)).thenReturn(silo);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new SeguimientoService(repository, mock(SiloRepository.class), acceso);
    }
    @Test void reposicionExigeSupervisorYFechaFutura() {
        assertThrows(ResponseStatusException.class, () -> service.crear(1L, SeguimientoSilo.Tipo.REPOSICION, "Entrega", LocalDateTime.now().minusDays(1), 1000.0));
        verify(acceso).exigirSupervisor(); verify(repository, never()).save(any());
    }
    @Test void descripcionVaciaNoSeGuarda() {
        assertThrows(ResponseStatusException.class, () -> service.crear(1L, SeguimientoSilo.Tipo.INCIDENCIA, "   ", null, null));
        verify(repository, never()).save(any());
    }
    @Test void programaReposicionSinConfirmarRecepcion() {
        var r = service.crear(1L, SeguimientoSilo.Tipo.REPOSICION, " Entrega mañana ", LocalDateTime.now().plusDays(1), 1000.0);
        assertEquals(SeguimientoSilo.Estado.PROGRAMADA, r.getEstado());
        assertEquals("Entrega mañana", r.getDescripcion()); assertNull(r.getIdMovimiento());
        assertEquals(1000.0, r.getCantidadProgramada()); assertEquals(0.0, r.getCantidadRecibida());
    }
    @Test void cantidadObligatoriaYCapacidad() {
        assertThrows(ResponseStatusException.class, () -> service.crear(1L, SeguimientoSilo.Tipo.REPOSICION, "Entrega", LocalDateTime.now().plusDays(1), null));
        assertThrows(ResponseStatusException.class, () -> service.crear(1L, SeguimientoSilo.Tipo.REPOSICION, "Entrega", LocalDateTime.now().plusDays(1), 2001.0));
        verify(repository, never()).save(any());
    }
    @Test void incidenciaQuedaPendiente() {
        var r = service.crear(1L, SeguimientoSilo.Tipo.INCIDENCIA, "Tapa dañada", null, null);
        assertEquals(SeguimientoSilo.Estado.PENDIENTE, r.getEstado());
        assertNull(r.getFechaProgramada()); verify(acceso).exigirReporteIncidencia();
    }
}

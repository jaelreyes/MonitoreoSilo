package com.example.monitoreosilo.service;

import com.example.monitoreosilo.dto.Cuentas.*;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.UsuarioRepository;
import com.example.monitoreosilo.seguridad.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecuperacionServiceTest {
    @Test void nuevaSolicitudPermiteReemplazoVerificadoSinRenovarPlazoNiIntentos() {
        var usuarios = mock(UsuarioRepository.class);
        var acceso = mock(AccesoApi.class);
        var reloj = mock(Clock.class);
        var inicio = Instant.now();
        when(reloj.instant()).thenReturn(inicio);
        Usuario u = new Usuario();
        u.setId(1L);
        u.setRut("12345678-5");
        u.setRol(RolUsuario.OPERARIO);
        u.setIdGranja(1L);
        Usuario admin = new Usuario();
        admin.setId(2L);
        when(acceso.exigirAdministrador()).thenReturn(admin);
        when(usuarios.findLockedByRut(u.getRut())).thenReturn(Optional.of(u));
        when(usuarios.findLockedById(1L)).thenReturn(Optional.of(u));
        when(usuarios.findAllById(any())).thenReturn(List.of(u));
        var servicio = new RecuperacionService(usuarios, acceso, new SesionesApi(), reloj);
        var verificado = new Verificacion(true);
        var nueva = UUID.randomUUID() + "a1";
        servicio.solicitar(" 12.345.678-5 ");
        var primero = servicio.emitir(1L, verificado);
        assertTrue(servicio.pendientes().isEmpty());
        assertThrows(ResponseStatusException.class, () -> servicio.emitir(1L, verificado));
        var fallo = new Confirmacion(u.getRut(), "", nueva);
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(fallo));
        when(reloj.instant()).thenReturn(inicio.plusSeconds(90));
        servicio.solicitar(u.getRut());
        servicio.solicitar(u.getRut());
        assertEquals(1, servicio.pendientes().size());
        assertThrows(ResponseStatusException.class, () -> servicio.emitir(1L, new Verificacion(false)));
        var segundo = servicio.emitir(1L, verificado);
        assertEquals(primero.vence(), segundo.vence());
        assertTrue(servicio.pendientes().isEmpty());
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new Confirmacion(u.getRut(), primero.codigo(), nueva)));
        for (int i = 0; i < 3; i++)
            assertThrows(ResponseStatusException.class, () -> servicio.confirmar(fallo));
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new Confirmacion(u.getRut(), segundo.codigo(), nueva)));
        assertNull(u.getPassword());

        servicio.solicitar(u.getRut());
        var tercero = servicio.emitir(1L, verificado);
        servicio.solicitar(u.getRut());
        servicio.confirmar(new Confirmacion(u.getRut(), tercero.codigo(), nueva));
        assertTrue(servicio.pendientes().isEmpty());
        assertNotNull(u.getPassword());

        servicio.solicitar(u.getRut());
        var cuarto = servicio.emitir(1L, verificado);
        servicio.solicitar(u.getRut());
        when(reloj.instant()).thenReturn(cuarto.vence());
        assertEquals(1, servicio.pendientes().size());
        when(reloj.instant()).thenReturn(cuarto.vence().plusSeconds(86400));
        assertTrue(servicio.pendientes().isEmpty());
    }

    @Test void codigoExpiraAlCumplirDiezMinutos() {
        var usuarios = mock(UsuarioRepository.class);
        var acceso = mock(AccesoApi.class);
        var sesiones = new SesionesApi();
        var reloj = mock(Clock.class);
        var inicio = Instant.now();
        when(reloj.instant()).thenReturn(inicio);
        Usuario u = new Usuario();
        u.setId(1L);
        u.setRut("12345678-5");
        u.setRol(RolUsuario.OPERARIO);
        u.setIdGranja(1L);
        Usuario admin = new Usuario();
        admin.setId(2L);
        when(acceso.exigirAdministrador()).thenReturn(admin);
        when(usuarios.findLockedByRut(u.getRut())).thenReturn(Optional.of(u));
        when(usuarios.findLockedById(u.getId())).thenReturn(Optional.of(u));
        var servicio = new RecuperacionService(usuarios, acceso, sesiones, reloj);
        servicio.solicitar(u.getRut());
        Codigo codigo = servicio.emitir(1L, new Verificacion(true));
        assertEquals(inicio.plusSeconds(600), codigo.vence());
        when(reloj.instant()).thenReturn(codigo.vence());
        assertThrows(ResponseStatusException.class, () -> servicio.confirmar(
                new Confirmacion(u.getRut(), codigo.codigo(), UUID.randomUUID() + "a1")));
        assertNull(u.getPassword());
    }

    @Test void validacionesDeAlta() {
        assertEquals("12345678-5", ValidadorCuenta.rutNuevo("12.345.678-5"));
        assertThrows(ResponseStatusException.class, () -> ValidadorCuenta.rutNuevo("12345678-9"));
        assertThrows(ResponseStatusException.class, () -> ValidadorCuenta.nombre("  "));
        assertThrows(ResponseStatusException.class, () -> ValidadorCuenta.password("1"));
        assertThrows(ResponseStatusException.class, () -> ValidadorCuenta.password("á".repeat(36) + "1"));
    }
}

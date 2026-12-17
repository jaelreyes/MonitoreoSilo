package com.example.monitoreosilo.seguridad;

import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.example.monitoreosilo.model.RolUsuario.*;

class AccesoApiTest {
    private void comprobar(boolean permitido, Runnable accion) {
        if (permitido) assertDoesNotThrow(accion::run);
        else assertEquals(403, assertThrows(ResponseStatusException.class, accion::run).getStatusCode().value());
    }

    @Test void permisosExplicitosPorRolYGranja() {
        var acceso = spy(new AccesoApi(mock(UsuarioRepository.class), mock(SiloRepository.class)));
        Usuario u = new Usuario();
        u.setIdGranja(1L);
        doReturn(u).when(acceso).usuario();
        for (RolUsuario rol : RolUsuario.values()) {
            u.setRol(rol);
            assertEquals(rol != ADMINISTRADOR, acceso.puedeVerGranja(1L));
            assertEquals(rol == SUPERVISOR || rol == JEFATURA, acceso.puedeVerGranja(2L));
            comprobar(rol == ADMINISTRADOR, acceso::exigirAdministrador);
            comprobar(rol == OPERARIO, acceso::exigirOperario);
            comprobar(rol == SUPERVISOR, acceso::exigirSupervisor);
            comprobar(rol == JEFATURA, acceso::exigirJefatura);
            comprobar(rol == OPERARIO || rol == SUPERVISOR, acceso::exigirRevisionAlerta);
            comprobar(rol == OPERARIO || rol == SUPERVISOR, acceso::exigirReporteIncidencia);
        }
    }
}

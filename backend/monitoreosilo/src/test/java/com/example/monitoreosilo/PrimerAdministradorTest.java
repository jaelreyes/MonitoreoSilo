package com.example.monitoreosilo;

import com.example.monitoreosilo.dto.Cuentas.Alta;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.service.UsuarioService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.datasource.url=jdbc:h2:mem:alta_inicial;MODE=MariaDB")
class PrimerAdministradorTest {
    @Test void altaLocalSoloUnaVez(@Autowired UsuarioService servicio, @Autowired UsuarioRepository usuarios,
                                  @Autowired GranjaRepository granjas) {
        Long id = granjas.save(new Granja()).getId();
        var datos = new Alta("Alta inicial", "12345678-5", UUID.randomUUID() + "a1",
                RolUsuario.ADMINISTRADOR, id);
        servicio.primerAdministrador(datos);
        Usuario u = usuarios.findByRut(datos.rut()).orElseThrow();
        assertTrue(u.habilitado());
        assertTrue(u.passwordCoincide(datos.password()));
        assertEquals(RolUsuario.ADMINISTRADOR, u.getRol());
        assertThrows(ResponseStatusException.class, () -> servicio.primerAdministrador(
                new Alta("Otra cuenta", "11111111-1", UUID.randomUUID() + "a1", RolUsuario.ADMINISTRADOR, id)));
        assertEquals(1, usuarios.count());
    }
}

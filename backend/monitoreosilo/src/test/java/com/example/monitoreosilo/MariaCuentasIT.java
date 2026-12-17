package com.example.monitoreosilo;

import com.example.monitoreosilo.dto.Cuentas.Alta;
import com.example.monitoreosilo.model.RolUsuario;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.service.UsuarioService;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

// Ejecución opcional con -Dtest=MariaCuentasIT. Solo sobre una copia local migrada.
@SpringBootTest
@Transactional
class MariaCuentasIT {
    @DynamicPropertySource
    static void conexion(DynamicPropertyRegistry r) {
        String base = System.getenv("EFT_COPIA");
        if (base == null || !base.matches("monitoreo_eft_[0-9_]+")) throw new IllegalStateException("Falta copia");
        r.add("spring.datasource.url", () -> "jdbc:mysql://127.0.0.1:3306/" + base + "?useSSL=false");
        r.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        r.add("spring.datasource.username", () -> System.getenv("EFT_USUARIO"));
        r.add("spring.datasource.password", () -> System.getenv().getOrDefault("EFT_CLAVE", ""));
        r.add("spring.jpa.hibernate.ddl-auto", () -> "none");
        r.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.community.dialect.MariaDBLegacyDialect");
        r.add("app.demo.enabled", () -> "false");
    }

    @Test void altaLoginYPermisos(@Autowired JdbcTemplate jdbc, @Autowired UsuarioService servicio,
            @Autowired GranjaRepository granjas, @Autowired UsuarioRepository usuarios,
            @Autowired WebApplicationContext contexto, @Autowired FilterChainProxy seguridad,
            @Autowired ObjectMapper json) throws Exception {
        assertEquals(System.getenv("EFT_COPIA"), jdbc.queryForObject("SELECT DATABASE()", String.class));
        var mvc = MockMvcBuilders.webAppContextSetup(contexto).addFilters(seguridad).build();
        long inicial = usuarios.count();
        String clave = UUID.randomUUID() + "a1";
        String rut = java.util.stream.IntStream.rangeClosed(1,9).mapToObj(i -> (""+i).repeat(8)+"-"+i)
                .filter(r -> usuarios.findByRut(r).isEmpty()).findFirst().orElseThrow();
        servicio.primerAdministrador(new Alta("Prueba local", rut, clave, RolUsuario.ADMINISTRADOR,
                granjas.findAll().getFirst().getId()));
        assertEquals(inicial + 1, usuarios.count());
        var login = mvc.perform(post("/api/auth/login").contentType("application/json")
                .content(json.writeValueAsBytes(Map.of("rut",rut,"password",clave)))).andReturn().getResponse();
        assertEquals(200, login.getStatus());
        String auth = "Bearer " + json.readTree(login.getContentAsByteArray()).get("token").asString();
        var lista = mvc.perform(get("/api/admin/usuarios").header("Authorization",auth)).andReturn().getResponse();
        assertEquals(200, lista.getStatus());
        assertEquals(inicial + 1, json.readTree(lista.getContentAsByteArray()).size());
        assertEquals(403, mvc.perform(get("/api/silos").header("Authorization",auth)).andReturn().getResponse().getStatus());
    }
}

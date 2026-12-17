package com.example.monitoreosilo;

import com.example.monitoreosilo.dto.Cuentas.Alta;
import com.example.monitoreosilo.model.*;
import com.example.monitoreosilo.repository.*;
import com.example.monitoreosilo.seguridad.SesionesApi;
import com.example.monitoreosilo.service.UsuarioService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import static com.example.monitoreosilo.model.RolUsuario.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
class CuentasApiTest {
    @Autowired WebApplicationContext contexto;
    @Autowired FilterChainProxy seguridad;
    @Autowired UsuarioRepository usuarios;
    @Autowired GranjaRepository granjas;
    @Autowired SiloRepository silos;
    @Autowired AlertaRepository alertas;
    @Autowired UsuarioService servicio;
    @Autowired SesionesApi sesiones;
    @Autowired ObjectMapper json;
    private MockMvc mvc;
    private Long granja;
    private String admin;
    private final String clave = claveNueva();

    private static String claveNueva() { return UUID.randomUUID() + "a1"; }

    @BeforeEach void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).addFilters(seguridad).build();
        // Estas pruebas solo se ejecutan contra H2 en memoria. Identificadores independientes por caso.
        granja = granjas.save(new Granja()).getId();
        admin = sesiones.crear(cuenta(ADMINISTRADOR).getId());
    }

    private Usuario cuenta(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setNombre("Nombre Prueba");
        u.setRut(UUID.randomUUID().toString());
        u.setRol(rol);
        u.setIdGranja(granja);
        u.asignarPassword(clave);
        return usuarios.save(u);
    }

    private String enviar(String metodo, String ruta, String token, Object cuerpo, int esperado) throws Exception {
        var req = request(org.springframework.http.HttpMethod.valueOf(metodo), "/api" + ruta);
        if (token != null) req.header("Authorization", "Bearer " + token);
        if (cuerpo != null) req.contentType("application/json").content(json.writeValueAsBytes(cuerpo));
        var respuesta = mvc.perform(req).andReturn().getResponse();
        assertEquals(esperado, respuesta.getStatus(), metodo + " " + ruta);
        return respuesta.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private String login(String rut, String password, int estado) throws Exception {
        String r = enviar("POST", "/auth/login", null, Map.of("rut", rut, "password", password), estado);
        return json.readTree(r).path("token").asString("");
    }

    @Test void accesoHistoricoNoExigeRevalidarDigitoYConservaRespuesta() throws Exception {
        Usuario u = cuenta(OPERARIO);
        u.setRut("12345678-9");
        usuarios.save(u);
        String token = login("12.345.678-9", clave, 200);
        enviar("GET", "/usuarios", token, null, 200);
        enviar("GET", "/usuarios/" + u.getId(), token, null, 200);
        enviar("GET", "/usuarios/" + sesiones.identificar(admin), token, null, 403);
        enviar("POST", "/auth/logout", token, null, 204);
        enviar("GET", "/usuarios/me", token, null, 401);
    }

    @Test void registroPublicoNoEscalaYRequiereAprobacion() throws Exception {
        String rut = "12345678-5";
        var datos = Map.of("rut", "12.345.678-5", "nombre", "Ana Pérez", "password", clave,
                "rol", "ADMINISTRADOR", "idGranja", granja, "estado", "ACTIVA");
        String respuesta = enviar("POST", "/auth/registro", null, datos, 202);
        assertEquals(respuesta, enviar("POST", "/auth/registro", null, datos, 202));
        Usuario u = usuarios.findByRut(rut).orElseThrow();
        assertEquals(OPERARIO, u.getRol());
        assertNull(u.getIdGranja());
        assertEquals(Usuario.Estado.PENDIENTE, u.getEstado());
        assertTrue(Encriptador.esBcrypt(u.getPassword()) && u.passwordCoincide(clave));
        login(rut, clave, 401);
        String ruta = "/admin/usuarios/" + u.getId();
        enviar("PATCH", ruta + "/estado", admin, Map.of("activa", true), 400);
        enviar("PUT", ruta, admin, Map.of("nombre", "Ana Pérez", "rol", "OPERARIO", "idGranja", granja), 200);
        enviar("PATCH", ruta + "/estado", admin, Map.of("activa", true), 200);
        String token = login(rut, clave, 200);
        assertFalse(token.isBlank());
        enviar("PATCH", ruta + "/estado", admin, Map.of("activa", false), 200);
        assertNull(sesiones.identificar(token));
        enviar("GET", "/usuarios/me", token, null, 401);
        enviar("GET", "/usuarios/me", sesiones.crear(u.getId()), null, 401);
        login(rut, clave, 401);
    }

    @Test void administracionYProteccionContraAutobaja() throws Exception {
        var alta = new Alta("Ana Pérez", "11111111-1", clave, SUPERVISOR, granja);
        enviar("POST", "/admin/usuarios", admin, alta, 201);
        enviar("POST", "/admin/usuarios", admin, alta, 409);
        Usuario u = usuarios.findByRut(alta.rut()).orElseThrow();
        assertEquals(SUPERVISOR, u.getRol());
        var cambio = Map.of("nombre", "Ana Díaz", "rol", "JEFATURA", "idGranja", granja);
        String propia = "/admin/usuarios/" + sesiones.identificar(admin);
        enviar("PATCH", propia + "/estado", admin, Map.of("activa", false), 409);
        enviar("PUT", propia, admin, cambio, 409);
        enviar("PUT", "/admin/usuarios/" + u.getId(), admin, cambio, 200);
        assertEquals(JEFATURA, usuarios.findById(u.getId()).orElseThrow().getRol());
        assertThrows(ResponseStatusException.class, () -> servicio.primerAdministrador(
                new Alta("Otro Admin", "22222222-2", clave, ADMINISTRADOR, granja)));
        String lista = enviar("GET", "/admin/usuarios", admin, null, 200);
        assertFalse(lista.contains("password") || lista.contains("token") || lista.contains("$2"));
        enviar("GET", "/admin/granjas", admin, null, 200);
    }

    @Test void cuatroRolesYContratoRealDeAlertas() throws Exception {
        Silo silo = new Silo();
        silo.setIdGranja(granja);
        silo = silos.save(silo);
        Alerta a = new Alerta();
        a.setLeida(false);
        a.setIdSilo(silo.getId());
        Long id = alertas.save(a).getId();
        enviar("GET", "/admin/usuarios", null, null, 401);
        for (var rol : RolUsuario.values()) {
            String token = sesiones.crear(cuenta(rol).getId());
            boolean esAdmin = rol == ADMINISTRADOR;
            enviar("GET", "/admin/usuarios", token, null, esAdmin ? 200 : 403);
            enviar("GET", "/usuarios/me", token, null, 200);
            for (String ruta : List.of("/silos", "/movimientos", "/alertas", "/granjas",
                    "/seguimientos/silo/" + silo.getId()))
                enviar("GET", ruta, token, null, esAdmin ? 403 : 200);
            enviar("PUT", "/alertas/" + id + "/marcar-leida", token, null,
                    rol == OPERARIO || rol == SUPERVISOR ? 200 : 403);
        }
        assertTrue(alertas.findById(id).orElseThrow().getLeida());
        for (String ruta : List.of("/movimientos", "/silos", "/seguimientos"))
            enviar("POST", ruta, admin, Map.of(), 403);
    }

    @Test void perfilSoloModificaNombreYCambioDeClaveRevocaSesiones() throws Exception {
        Usuario u = cuenta(OPERARIO);
        String token = sesiones.crear(u.getId());
        String otro = sesiones.crear(u.getId());
        String r = enviar("PUT", "/usuarios/me", token, Map.of("nombre", "Rosa Díaz",
                "rol", "ADMINISTRADOR", "estado", "DESACTIVADA", "rut", "otro", "idGranja", -1), 200);
        assertFalse(r.contains("password") || r.contains("token"));
        Usuario guardado = usuarios.findById(u.getId()).orElseThrow();
        assertEquals("Rosa Díaz", guardado.getNombre());
        assertEquals(OPERARIO, guardado.getRol());
        assertEquals(granja, guardado.getIdGranja());
        assertEquals(u.getRut(), guardado.getRut());
        String nueva = claveNueva();
        enviar("PUT", "/usuarios/me/password", token, Map.of("actual", nueva, "nueva", nueva), 400);
        enviar("PUT", "/usuarios/me/password", token, Map.of("actual", clave, "nueva", nueva), 204);
        assertNull(sesiones.identificar(token));
        assertNull(sesiones.identificar(otro));
        assertTrue(usuarios.findById(u.getId()).orElseThrow().passwordCoincide(nueva));
    }

    @Test void recuperacionAsistidaSinEnumeracionConLimiteYConsumoUnico() throws Exception {
        Usuario u = cuenta(OPERARIO);
        u.setRut("33333333-3");
        usuarios.save(u);
        String token = sesiones.crear(u.getId());
        String solicitar = "/auth/recuperacion/solicitar";
        String confirmar = "/auth/recuperacion/confirmar";
        String emitir = "/admin/usuarios/" + u.getId() + "/recuperacion";
        var verificada = Map.of("identidadVerificada", true);
        String respuesta = enviar("POST", solicitar, null, Map.of("rut", u.getRut()), 202);
        assertEquals("", respuesta);
        assertEquals(respuesta, enviar("POST", solicitar, null, Map.of("rut", "no existe"), 202));
        enviar("POST", emitir, token, verificada, 403);
        enviar("POST", emitir, admin, Map.of("identidadVerificada", false), 400);
        assertTrue(enviar("GET", "/admin/recuperaciones", admin, null, 200).contains(u.getRut()));
        String codigo = json.readTree(enviar("POST", emitir, admin, verificada, 200)).get("codigo").asString();
        String nueva = claveNueva();
        for (int i = 0; i < 5; i++) {
            enviar("POST", solicitar, null, Map.of("rut", u.getRut()), 202);
            enviar("POST", confirmar, null, Map.of("rut", u.getRut(), "codigo", "incorrecto", "nueva", nueva), 400);
        }
        enviar("POST", confirmar, null, Map.of("rut", u.getRut(), "codigo", codigo, "nueva", nueva), 400);
        enviar("POST", solicitar, null, Map.of("rut", u.getRut()), 202);
        codigo = json.readTree(enviar("POST", emitir, admin, verificada, 200)).get("codigo").asString();
        var datos = Map.of("rut", u.getRut(), "codigo", codigo, "nueva", nueva);
        enviar("POST", confirmar, null, datos, 204);
        enviar("POST", confirmar, null, datos, 400);
        assertNull(sesiones.identificar(token));
        login(u.getRut(), clave, 401);
        login(u.getRut(), nueva, 200);
    }
}

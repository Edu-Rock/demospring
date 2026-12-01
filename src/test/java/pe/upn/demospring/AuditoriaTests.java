package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.Filter;
import pe.upn.demospring.config.GuardiaConfiguracion;
import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.LoginRequest;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.EquipoService;

/** Correcciones de la auditoria previa al despliegue. */
@SpringBootTest
@Transactional
class AuditoriaTests {

    @Autowired
    WebApplicationContext contexto;

    @Autowired
    AuthService authService;

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    EquipoService equipoService;

    @Test
    void elTelefonoDelDelegadoSoloLoVeElAdmin() throws Exception {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Privada", LocalDate.now().plusDays(10), null, null, null));
        equipoService.inscribirEquipo(c.id(), new EquipoRequest("Los Halcones", "Ana", "987654321", List.of()));
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class))
                .build();
        String ruta = "/api/campeonatos/" + c.id() + "/equipos";

        String tokenCliente = authService.ingresarConGoogle(new DatosGoogle("curioso@gmail.com", "Curioso", null)).token();
        String tokenAdmin = authService.autenticar(new LoginRequest("admin", "admin-test")).token();

        assertFalse(cuerpo(mvc, get(ruta), null).contains("987654321"), "Sin sesion no se ve");
        assertFalse(cuerpo(mvc, get(ruta), tokenCliente).contains("987654321"), "Un CLIENTE no ve telefonos ajenos");
        assertTrue(cuerpo(mvc, get(ruta), tokenAdmin).contains("987654321"), "El ADMIN si lo ve");
    }

    @Test
    void conPostgresNoArrancaConLasClavesDeEjemplo() {
        String postgres = "jdbc:postgresql://servidor:5432/postgres";
        String jwtPropio = "una-frase-secreta-propia-de-mas-de-32-caracteres";
        assertEquals(2, GuardiaConfiguracion.problemas(postgres, "admin123",
                "clave-solo-desarrollo-cambiar-en-produccion-0123456789", false).size());
        assertEquals(1, GuardiaConfiguracion.problemas(postgres, "UnaClavePropia-2026", "corta", false).size());
        assertTrue(GuardiaConfiguracion.problemas(postgres, "UnaClavePropia-2026", jwtPropio, true).isEmpty());
        // En tu PC con H2 (pruebas, desarrollo sin .env) no se exige nada
        assertTrue(GuardiaConfiguracion.problemas("jdbc:h2:mem:x", "admin123", "x", false).isEmpty());
        // En Render sin DB_URL: se detiene (si no, usaria H2 en memoria y perderia los datos)
        assertEquals(List.of("define DB_URL, DB_USER y DB_PASSWORD (Supabase)"),
                GuardiaConfiguracion.problemas("jdbc:h2:mem:x", "UnaClavePropia-2026", jwtPropio, true));
    }

    private static String cuerpo(MockMvc mvc, MockHttpServletRequestBuilder peticion, String token) throws Exception {
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion).andReturn().getResponse().getContentAsString();
    }
}
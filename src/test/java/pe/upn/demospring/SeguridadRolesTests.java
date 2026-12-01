package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.Filter;
import pe.upn.demospring.dto.LoginRequest;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;

/**
 * Reglas de SecurityConfig por rol, pasando por los filtros reales de Spring Security:
 * sin token 401, CLIENTE en rutas de administracion 403, ADMIN pasa.
 */
@SpringBootTest
@Transactional
class SeguridadRolesTests {

    @Autowired
    WebApplicationContext contexto;

    @Autowired
    AuthService authService;

    @Autowired
    JwtEncoder jwtEncoder;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class))
                .build();
    }

    private int estado(MockHttpServletRequestBuilder peticion, String token) throws Exception {
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion).andReturn().getResponse().getStatus();
    }

    private String tokenCliente() {
        return authService.ingresarConGoogle(new DatosGoogle("cliente@gmail.com", "Cliente", null)).token();
    }

    private String tokenAdmin() {
        return authService.autenticar(new LoginRequest("admin", "admin-test")).token();
    }

    @Test
    void catalogoEsPublico() throws Exception {
        assertEquals(200, estado(get("/api/canchas"), null));
    }

    @Test
    void sinTokenLaAdministracionResponde401() throws Exception {
        assertEquals(401, estado(get("/api/reservas"), null));
        assertEquals(401, estado(get("/api/mis-reservas"), null));
    }

    @Test
    void clienteNoEntraARutasDeAdministracion() throws Exception {
        String token = tokenCliente();
        assertEquals(403, estado(get("/api/reservas"), token));
        assertEquals(403, estado(get("/api/reportes/resumen"), token));
    }

    @Test
    void clienteSiVeSusReservas() throws Exception {
        assertEquals(200, estado(get("/api/mis-reservas"), tokenCliente()));
    }

    @Test
    void adminEntraALaAdministracion() throws Exception {
        assertEquals(200, estado(get("/api/reservas"), tokenAdmin()));
    }

    @Test
    void tokenAntiguoSinRolesYaNoEsAdmin() throws Exception {
        // Asi eran los tokens antes de la fase 5: hay que volver a iniciar sesion
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("demospring").subject("admin").issuedAt(ahora).expiresAt(ahora.plusSeconds(600)).build();
        String antiguo = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        assertEquals(403, estado(get("/api/reservas"), antiguo));
    }
}
package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.LoginRequest;
import pe.upn.demospring.dto.TokenResponse;
import pe.upn.demospring.repository.UsuarioRepository;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.security.VerificadorGoogle;

/**
 * Login con Google (fase 5). No se conecta a Google: se prueban las reglas de validacion
 * del ID token y lo que pasa DESPUES de verificarlo (crear usuario, rol y JWT propio).
 */
@SpringBootTest
@Transactional
class AuthGoogleTests {

    private static final String CLIENT_ID = "cliente-de-prueba.apps.googleusercontent.com";
    private static final OAuth2TokenValidator<Jwt> VALIDADOR = VerificadorGoogle.validador(CLIENT_ID);

    @Autowired
    AuthService authService;

    @Autowired
    UsuarioRepository usuarioRepository;

    @Autowired
    JwtDecoder jwtDecoder;

    /** ID token "como el de Google", con los datos que se quieran alterar en cada prueba. */
    private Jwt tokenGoogle(String emisor, String audiencia, boolean correoVerificado, Instant vence, String email) {
        return Jwt.withTokenValue("token-de-prueba")
                .header("alg", "RS256")
                .claim("iss", emisor)
                .audience(List.of(audiencia))
                .subject("1234567890")
                .claim("email", email)
                .claim("email_verified", correoVerificado)
                .claim("name", "Ana Perez")
                .claim("picture", "https://lh3.googleusercontent.com/a/foto")
                .issuedAt(vence.minusSeconds(3600))
                .expiresAt(vence)
                .build();
    }

    private Jwt tokenValido(String email) {
        return tokenGoogle("https://accounts.google.com", CLIENT_ID, true, Instant.now().plusSeconds(3600), email);
    }

    @Test
    void tokenValidoDeGoogleSeAcepta() {
        assertFalse(VALIDADOR.validate(tokenValido("ana@gmail.com")).hasErrors());
        // Google tambien emite tokens con el emisor sin "https://"
        Jwt sinHttps = tokenGoogle("accounts.google.com", CLIENT_ID, true, Instant.now().plusSeconds(3600), "ana@gmail.com");
        assertFalse(VALIDADOR.validate(sinHttps).hasErrors());
    }

    @Test
    void tokenEmitidoParaOtraAplicacionSeRechaza() {
        Jwt otraApp = tokenGoogle("https://accounts.google.com", "otra-app.apps.googleusercontent.com", true,
                Instant.now().plusSeconds(3600), "ana@gmail.com");
        assertTrue(VALIDADOR.validate(otraApp).hasErrors());
    }

    @Test
    void tokenDeOtroEmisorSeRechaza() {
        Jwt falso = tokenGoogle("https://pagina-falsa.com", CLIENT_ID, true, Instant.now().plusSeconds(3600),
                "ana@gmail.com");
        assertTrue(VALIDADOR.validate(falso).hasErrors());
    }

    @Test
    void correoNoVerificadoSeRechaza() {
        Jwt noVerificado = tokenGoogle("https://accounts.google.com", CLIENT_ID, false,
                Instant.now().plusSeconds(3600), "ana@gmail.com");
        assertTrue(VALIDADOR.validate(noVerificado).hasErrors());
    }

    @Test
    void tokenVencidoSeRechaza() {
        Jwt vencido = tokenGoogle("https://accounts.google.com", CLIENT_ID, true,
                Instant.now().minusSeconds(7200), "ana@gmail.com");
        assertTrue(VALIDADOR.validate(vencido).hasErrors());
    }

    @Test
    void primerIngresoCreaClienteYElSegundoActualizaSusDatos() {
        long antes = usuarioRepository.count();

        TokenResponse primero = authService.ingresarConGoogle(new DatosGoogle("ana@gmail.com", "Ana Perez", null));
        assertEquals("CLIENTE", primero.rol());
        assertEquals("Ana Perez", primero.nombre());
        assertEquals(antes + 1, usuarioRepository.count());

        TokenResponse segundo = authService.ingresarConGoogle(
                new DatosGoogle("ana@gmail.com", "Ana Perez Rojas", "https://foto.nueva"));
        assertEquals("Ana Perez Rojas", segundo.nombre());
        assertEquals(antes + 1, usuarioRepository.count(), "No debe duplicar al usuario");
        assertEquals("https://foto.nueva", usuarioRepository.findByEmail("ana@gmail.com").orElseThrow().getFotoUrl());
    }

    @Test
    void correoListadoEnAdminEmailsEntraComoAdminSinImportarMayusculas() {
        DatosGoogle datos = VerificadorGoogle.extraerDatos(tokenValido("Jefe.Recinto@Gmail.com"));
        assertEquals("jefe.recinto@gmail.com", datos.email());

        TokenResponse respuesta = authService.ingresarConGoogle(datos);
        assertEquals("ADMIN", respuesta.rol());
    }

    @Test
    void elJwtPropioLlevaRolNombreYCorreo() {
        TokenResponse respuesta = authService.ingresarConGoogle(new DatosGoogle("luis@gmail.com", "Luis", null));

        Jwt nuestro = jwtDecoder.decode(respuesta.token());
        assertEquals(List.of("CLIENTE"), nuestro.getClaimAsStringList("roles"));
        assertEquals("luis@gmail.com", nuestro.getClaimAsString("email"));
        assertEquals("Luis", nuestro.getClaimAsString("nombre"));
    }

    @Test
    void administradorConUsuarioYClaveRecibeRolAdmin() {
        TokenResponse respuesta = authService.autenticar(new LoginRequest("admin", "admin-test"));

        assertEquals("ADMIN", respuesta.rol());
        assertNull(respuesta.email());
        assertEquals(List.of("ADMIN"), jwtDecoder.decode(respuesta.token()).getClaimAsStringList("roles"));
    }
}
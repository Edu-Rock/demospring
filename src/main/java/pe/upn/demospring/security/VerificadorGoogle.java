package pe.upn.demospring.security;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import pe.upn.demospring.exception.TokenGoogleInvalidoException;

/**
 * Verifica el ID token que Google entrega al navegador ("Continuar con Google").
 *
 * El navegador NO es de confianza: cualquiera podria enviar un token inventado.
 * Por eso aqui se comprueba que:
 *  1. La firma sea de Google (llaves publicas de googleapis.com/oauth2/v3/certs, RS256).
 *  2. No este vencido (exp) ni sea del futuro (iat).
 *  3. Lo haya emitido Google (iss = accounts.google.com).
 *  4. Sea para ESTA aplicacion (aud = nuestro ID de cliente), no para otra web.
 *  5. El correo este verificado por Google (email_verified = true).
 *
 * Se usa Nimbus (spring-security-oauth2-jose), que ya estaba en el pom: no hay dependencias nuevas.
 * No es un bean JwtDecoder a proposito, para no confundirse con el decodificador de NUESTROS tokens.
 */
@Component
public class VerificadorGoogle {
    static final String LLAVES_GOOGLE = "https://www.googleapis.com/oauth2/v3/certs";
    static final Set<String> EMISORES_GOOGLE = Set.of("accounts.google.com", "https://accounts.google.com");

    private final String clientId;
    private final NimbusJwtDecoder decodificador;

    /**
     * GOOGLE_CLIENT_ID se puede definir en el .env o en Render; si no, se usa el ID del proyecto.
     * El ID de cliente NO es secreto (tambien esta en el frontend). El "secreto del cliente" no se usa.
     */
    public VerificadorGoogle(
            @Value("${GOOGLE_CLIENT_ID:385753730469-2olgoq86lmc3o1jeh40bap9np34cr78a.apps.googleusercontent.com}")
            String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
        // build() no se conecta a Internet: las llaves se descargan (y se cachean) en la primera verificacion
        this.decodificador = NimbusJwtDecoder.withJwkSetUri(LLAVES_GOOGLE).build();
        this.decodificador.setJwtValidator(validador(this.clientId));
    }

    public DatosGoogle verificar(String idToken) {
        if (clientId.isEmpty()) {
            throw new IllegalStateException("El inicio de sesion con Google no esta configurado (falta GOOGLE_CLIENT_ID)");
        }
        Jwt jwt;
        try {
            jwt = decodificador.decode(idToken);
        } catch (JwtException ex) {
            throw new TokenGoogleInvalidoException("La cuenta de Google no pudo verificarse. Intenta iniciar sesion de nuevo.");
        }
        return extraerDatos(jwt);
    }

    /** Reglas 2 a 5 (la firma la revisa Nimbus). Es estatico para probarlo sin conexion a Google. */
    public static OAuth2TokenValidator<Jwt> validador(String clientId) {
        OAuth2TokenValidator<Jwt> reglasGoogle = jwt -> {
            String emisor = jwt.getClaimAsString("iss");
            if (emisor == null || !EMISORES_GOOGLE.contains(emisor)) {
                return falla("El token no fue emitido por Google");
            }
            List<String> audiencia = jwt.getAudience();
            if (audiencia == null || !audiencia.contains(clientId)) {
                return falla("El token fue emitido para otra aplicacion");
            }
            if (!Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified")) || jwt.getClaimAsString("email") == null) {
                return falla("El correo de la cuenta de Google no esta verificado");
            }
            return OAuth2TokenValidatorResult.success();
        };
        return new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), reglasGoogle);
    }

    public static DatosGoogle extraerDatos(Jwt jwt) {
        String email = jwt.getClaimAsString("email").trim().toLowerCase(Locale.ROOT);
        String nombre = jwt.getClaimAsString("name");
        if (nombre == null || nombre.isBlank()) {
            nombre = email.substring(0, email.indexOf('@'));
        }
        nombre = nombre.trim();
        if (nombre.length() > 100) {
            nombre = nombre.substring(0, 100);
        }
        String foto = jwt.getClaimAsString("picture");
        if (foto != null && foto.length() > 500) {
            foto = null;
        }
        return new DatosGoogle(email, nombre, foto);
    }

    private static OAuth2TokenValidatorResult falla(String descripcion) {
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", descripcion, null));
    }
}
package pe.upn.demospring.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Evita desplegar con los valores de ejemplo de application.properties.
 *
 * Esos valores por defecto (clave admin123 y el JWT_SECRET de desarrollo) estan publicados en GitHub.
 * Si en Render se olvida una variable de entorno, la aplicacion arrancaria con ellos y cualquiera podria
 * entrar como administrador o fabricar tokens. Por eso, cuando la base de datos es PostgreSQL (Supabase),
 * la aplicacion NO arranca hasta que esas variables tengan valores propios.
 * En Render (variable RENDER=true, la pone Render sola) ademas se exige DB_URL: sin ella la aplicacion
 * arrancaria con H2 en memoria y los datos se perderian en cada reinicio.
 * En tu PC con H2 (pruebas y desarrollo sin .env) no se exige nada.
 */
@Component
public class GuardiaConfiguracion {
    static final String CLAVE_DEMO = "admin123";
    static final String JWT_DEMO = "clave-solo-desarrollo-cambiar-en-produccion-0123456789";

    private final String urlBaseDatos;
    private final String claveAdmin;
    private final String secretoJwt;
    private final boolean enRender;

    public GuardiaConfiguracion(
            @Value("${spring.datasource.url:}") String urlBaseDatos,
            @Value("${app.security.admin-password:}") String claveAdmin,
            @Value("${app.security.jwt.secret:}") String secretoJwt,
            @Value("${RENDER:false}") boolean enRender) {
        this.urlBaseDatos = urlBaseDatos;
        this.claveAdmin = claveAdmin;
        this.secretoJwt = secretoJwt;
        this.enRender = enRender;
    }

    @PostConstruct
    void verificar() {
        List<String> problemas = problemas(urlBaseDatos, claveAdmin, secretoJwt, enRender);
        if (!problemas.isEmpty()) {
            throw new IllegalStateException("Configuracion insegura para produccion: " + String.join("; ", problemas));
        }
    }

    /** Lista de variables que faltan o usan el valor de ejemplo (vacia = todo bien). */
    public static List<String> problemas(String urlBaseDatos, String claveAdmin, String secretoJwt, boolean enRender) {
        List<String> problemas = new ArrayList<>();
        boolean postgres = urlBaseDatos != null && urlBaseDatos.startsWith("jdbc:postgresql");
        if (!postgres && !enRender) {
            return problemas;
        }
        if (!postgres) {
            problemas.add("define DB_URL, DB_USER y DB_PASSWORD (Supabase)");
        }
        if (claveAdmin == null || claveAdmin.isBlank() || CLAVE_DEMO.equals(claveAdmin)) {
            problemas.add("define ADMIN_PASSWORD con una clave propia");
        }
        if (secretoJwt == null || secretoJwt.length() < 32 || JWT_DEMO.equals(secretoJwt)) {
            problemas.add("define JWT_SECRET con una frase propia de al menos 32 caracteres");
        }
        return problemas;
    }
}
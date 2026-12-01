package pe.upn.demospring.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // API stateless con JWT: no usa cookies de sesion
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/", "/api/auth/**", "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**")
                        .permitAll()
                        // Catalogo publico (solo lectura)
                        .requestMatchers(HttpMethod.GET, "/api/canchas/**", "/api/campeonatos/**").permitAll()
                        // Disponibilidad de horarios: publica (no expone datos de clientes)
                        .requestMatchers(HttpMethod.GET, "/api/reservas/disponibilidad").permitAll()
                        // Comunicados vigentes de la portada: publicos (solo esa ruta; /todos sigue siendo ADMIN)
                        .requestMatchers(HttpMethod.GET, "/api/comunicados").permitAll()
                        // Reservas propias del cliente que entro con Google (y del admin)
                        .requestMatchers("/api/mis-reservas/**").hasAnyRole("CLIENTE", "ADMIN")
                        // Inscripcion en linea de equipos del cliente que entro con Google (y del admin)
                        .requestMatchers("/api/mis-inscripciones/**").hasAnyRole("CLIENTE", "ADMIN")
                        // Todo lo demas (escrituras, listado de reservas, reportes): solo ADMIN
                        .anyRequest().hasRole("ADMIN"))
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorDeRoles())));
        return http.build();
    }

    /**
     * Lee el claim "roles" de nuestro JWT (["ADMIN"] o ["CLIENTE"]) y lo convierte
     * en las autoridades ROLE_ADMIN / ROLE_CLIENTE que usan hasRole(...) y hasAnyRole(...).
     */
    static JwtAuthenticationConverter convertidorDeRoles() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(roles);
        return convertidor;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(
            PasswordEncoder passwordEncoder,
            @Value("${app.security.admin-username}") String usuario,
            @Value("${app.security.admin-password}") String clave) {
        return new InMemoryUserDetailsManager(
                User.withUsername(usuario).password(passwordEncoder.encode(clave)).roles("ADMIN").build());
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins}") String origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origenes.split(","))
                .map(origen -> origen.trim())
                .toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
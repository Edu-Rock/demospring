package pe.upn.demospring.security;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.LoginRequest;
import pe.upn.demospring.dto.TokenResponse;
import pe.upn.demospring.entity.Rol;
import pe.upn.demospring.entity.Usuario;
import pe.upn.demospring.repository.UsuarioRepository;

/**
 * Emite NUESTRO JWT (HS256) en los dos tipos de ingreso:
 * - Usuario y clave del .env → rol ADMIN.
 * - Cuenta de Google → rol ADMIN si el correo esta en ADMIN_EMAILS; si no, CLIENTE.
 * El rol viaja en el claim "roles" y SecurityConfig lo usa para permitir o negar cada ruta.
 * ADMIN_EMAILS se lee del .env (o de las variables de entorno de Render), separado por comas.
 */
@Service
public class AuthService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration expiracion;
    private final VerificadorGoogle verificadorGoogle;
    private final UsuarioRepository usuarioRepository;
    private final Set<String> correosAdmin;

    public AuthService(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            @Value("${app.security.jwt.expiration-minutes}") long minutos,
            VerificadorGoogle verificadorGoogle,
            UsuarioRepository usuarioRepository,
            @Value("${ADMIN_EMAILS:}") String correosAdmin) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.expiracion = Duration.ofMinutes(minutos);
        this.verificadorGoogle = verificadorGoogle;
        this.usuarioRepository = usuarioRepository;
        this.correosAdmin = Arrays.stream(correosAdmin.split(","))
                .map(correo -> correo.trim().toLowerCase(Locale.ROOT))
                .filter(correo -> !correo.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    /** POST /api/auth/login: administrador con usuario y clave (se mantiene igual que antes). */
    public TokenResponse autenticar(LoginRequest solicitud) {
        UserDetails usuario;
        try {
            usuario = userDetailsService.loadUserByUsername(solicitud.username());
        } catch (UsernameNotFoundException ex) {
            throw new BadCredentialsException("Credenciales invalidas");
        }
        if (!passwordEncoder.matches(solicitud.password(), usuario.getPassword())) {
            throw new BadCredentialsException("Credenciales invalidas");
        }
        return emitir(usuario.getUsername(), Rol.ADMIN, "Administrador", null, null);
    }

    /** POST /api/auth/google: verifica el token con Google y devuelve nuestro JWT. */
    @Transactional
    public TokenResponse autenticarConGoogle(String idToken) {
        return ingresarConGoogle(verificadorGoogle.verificar(idToken));
    }

    /**
     * Crea el usuario en su primer ingreso (o actualiza nombre, foto y rol) y emite el JWT.
     * Recibe datos YA verificados; es publico para poder probarlo sin conectarse a Google.
     */
    @Transactional
    public TokenResponse ingresarConGoogle(DatosGoogle datos) {
        LocalDateTime ahora = LocalDateTime.now(ZONA_PERU);
        Rol rol = correosAdmin.contains(datos.email()) ? Rol.ADMIN : Rol.CLIENTE;

        Usuario usuario = usuarioRepository.findByEmail(datos.email())
                .map(existente -> {
                    existente.registrarAcceso(datos.nombre(), datos.foto(), rol, ahora);
                    return existente;
                })
                .orElseGet(() -> new Usuario(datos.email(), datos.nombre(), datos.foto(), rol, ahora));
        usuarioRepository.save(usuario);

        return emitir(usuario.getEmail(), rol, usuario.getNombre(), usuario.getEmail(), usuario.getFotoUrl());
    }

    private TokenResponse emitir(String sujeto, Rol rol, String nombre, String email, String foto) {
        Instant ahora = Instant.now();
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer("demospring")
                .subject(sujeto)
                .issuedAt(ahora)
                .expiresAt(ahora.plus(expiracion))
                .claim("roles", List.of(rol.name()))
                .claim("nombre", nombre);
        if (email != null) {
            claims.claim("email", email);
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new TokenResponse(token, "Bearer", expiracion.toSeconds(), rol.name(), nombre, email, foto);
    }
}
package pe.upn.demospring.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.GoogleLoginRequest;
import pe.upn.demospring.dto.LoginRequest;
import pe.upn.demospring.dto.TokenResponse;
import pe.upn.demospring.security.AuthService;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticacion")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Administrador con usuario y clave del .env (rol ADMIN)")
    public TokenResponse login(@Valid @RequestBody LoginRequest solicitud) {
        return authService.autenticar(solicitud);
    }

    @PostMapping("/google")
    @Operation(summary = "Ingreso con Google: recibe el ID token del boton y devuelve nuestro JWT (CLIENTE o ADMIN)")
    public TokenResponse google(@Valid @RequestBody GoogleLoginRequest solicitud) {
        return authService.autenticarConGoogle(solicitud.idToken());
    }
}
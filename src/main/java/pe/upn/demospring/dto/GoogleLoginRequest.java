package pe.upn.demospring.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/auth/google: el "credential" que devuelve el boton de Google. */
public record GoogleLoginRequest(
        @NotBlank(message = "El token de Google es obligatorio") String idToken) {
}
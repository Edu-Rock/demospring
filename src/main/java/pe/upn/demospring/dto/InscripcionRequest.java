package pe.upn.demospring.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST /api/mis-inscripciones (cliente con Google).
 * El delegado es la persona de la cuenta: no se envia.
 */
public record InscripcionRequest(
        @NotNull(message = "El id del campeonato es obligatorio")
        @Positive(message = "El id del campeonato debe ser positivo")
        Long idCampeonato,

        @NotBlank(message = "El nombre del equipo es obligatorio")
        @Size(max = 100, message = "El nombre del equipo no puede superar los 100 caracteres")
        String nombreEquipo,

        @NotBlank(message = "El telefono de contacto es obligatorio")
        @Size(max = 20, message = "El telefono no puede superar los 20 caracteres")
        @Pattern(regexp = "^[0-9+ ]*$", message = "El telefono solo admite numeros, espacios y +")
        String telefono,

        @Size(max = 30, message = "Un equipo puede tener como maximo 30 jugadores")
        List<@Valid JugadorRequest> jugadores) {
}
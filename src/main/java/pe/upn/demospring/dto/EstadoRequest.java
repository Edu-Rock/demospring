package pe.upn.demospring.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de los PATCH .../estado: solo el nuevo estado (ej. {"estado": "MANTENIMIENTO"}). */
public record EstadoRequest(
        @NotBlank(message = "El estado es obligatorio")
        String estado) {
}
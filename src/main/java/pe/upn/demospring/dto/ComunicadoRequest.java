package pe.upn.demospring.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST y PUT /api/comunicados (solo ADMIN). */
public record ComunicadoRequest(
        @NotBlank(message = "El titulo es obligatorio")
        @Size(max = 120, message = "El titulo no puede superar los 120 caracteres")
        String titulo,

        @NotBlank(message = "El contenido es obligatorio")
        @Size(max = 1000, message = "El contenido no puede superar los 1000 caracteres")
        String contenido,

        /** AVISO (por defecto), TORNEO, CANCHA o PROMOCION. */
        @Size(max = 20, message = "El tipo no puede superar los 20 caracteres")
        String tipo,

        Boolean fijado,

        /** Ultimo dia en que se muestra (opcional). No puede estar en el pasado. */
        LocalDate venceEl,

        /** Ruta interna para "Ver mas" (opcional), ej. /campeonatos/5 o /reservar. */
        @Size(max = 200, message = "El enlace no puede superar los 200 caracteres")
        @Pattern(regexp = "^(/[A-Za-z0-9/_\\-?=&.]*)?$", message = "El enlace debe ser una ruta interna que empiece con /")
        String enlace) {
}
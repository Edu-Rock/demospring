package pe.upn.demospring.dto;

import jakarta.validation.constraints.NotNull;

/** Cuerpo de PATCH /api/comunicados/{id}/fijado. */
public record FijadoRequest(@NotNull(message = "Indica si el comunicado va fijado (true o false)") Boolean fijado) {
}
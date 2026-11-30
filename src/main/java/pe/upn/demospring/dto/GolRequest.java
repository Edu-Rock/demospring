package pe.upn.demospring.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GolRequest(
        @NotNull(message = "El id del jugador es obligatorio")
        Long idJugador,

        @NotNull(message = "La cantidad de goles es obligatoria")
        @Min(value = 1, message = "La cantidad de goles debe ser al menos 1")
        Integer cantidad) {
}

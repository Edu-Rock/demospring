package pe.upn.demospring.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JugadorRequest(
        @NotBlank(message = "El nombre del jugador es obligatorio")
        @Size(max = 100, message = "El nombre del jugador no puede superar los 100 caracteres")
        String nombre,

        @Min(value = 0, message = "El numero de camiseta va de 0 a 99")
        @Max(value = 99, message = "El numero de camiseta va de 0 a 99")
        Integer numeroCamiseta) {
}

package pe.upn.demospring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CanchaRequest(
        @NotBlank(message = "El nombre de la cancha es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El tipo de grass es obligatorio")
        @Size(max = 50, message = "El tipo de grass no puede superar los 50 caracteres")
        String tipoGrass,

        @NotNull(message = "El precio por hora es obligatorio")
        @Positive(message = "El precio por hora debe ser mayor a 0")
        Double precioHora,

        @Size(max = 30, message = "El estado no puede superar los 30 caracteres")
        String estado) {
}

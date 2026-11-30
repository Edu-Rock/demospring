package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * El total a pagar NO viene del cliente: el backend lo calcula
 * (horas reservadas x precio por hora de la cancha).
 */
public record ReservaRequest(
        @NotNull(message = "El id de la cancha es obligatorio")
        @Positive(message = "El id de la cancha debe ser positivo")
        Long idCancha,

        @NotBlank(message = "El nombre del cliente es obligatorio")
        @Size(max = 100, message = "El nombre del cliente no puede superar los 100 caracteres")
        String clienteNombre,

        @Size(max = 20, message = "El telefono no puede superar los 20 caracteres")
        String clienteTelefono,

        @NotNull(message = "La fecha de la reserva es obligatoria")
        @FutureOrPresent(message = "La fecha de la reserva no puede estar en el pasado")
        LocalDate fechaReserva,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalTime horaInicio,

        @NotNull(message = "La hora de fin es obligatoria")
        LocalTime horaFin,

        @Size(max = 30, message = "El estado no puede superar los 30 caracteres")
        String estadoReserva) {
}

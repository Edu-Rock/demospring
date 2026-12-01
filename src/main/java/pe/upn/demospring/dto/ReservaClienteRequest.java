package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Reserva en linea hecha por un cliente (POST /api/mis-reservas).
 * No lleva nombre ni estado: el nombre sale de su cuenta de Google y el estado
 * siempre empieza en PENDIENTE (paga en el recinto; en la fase 6, con Yape).
 */
public record ReservaClienteRequest(
        @NotNull(message = "El id de la cancha es obligatorio")
        @Positive(message = "El id de la cancha debe ser positivo")
        Long idCancha,

        @Size(max = 20, message = "El telefono no puede superar los 20 caracteres")
        @Pattern(regexp = "^[0-9+ ]*$", message = "El telefono solo admite numeros, espacios y +")
        String clienteTelefono,

        @NotNull(message = "La fecha de la reserva es obligatoria")
        @FutureOrPresent(message = "La fecha de la reserva no puede estar en el pasado")
        LocalDate fechaReserva,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalTime horaInicio,

        @NotNull(message = "La hora de fin es obligatoria")
        LocalTime horaFin) {
}
package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

/**
 * Cancha y horario de un partido de torneo (PUT /api/partidos/{id}/programacion).
 * Mismas reglas que una reserva: horas exactas, dentro del horario de atencion y sin cruces (409).
 */
public record ProgramacionRequest(
        @NotNull(message = "La cancha es obligatoria")
        Long idCancha,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate fecha,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalTime horaInicio,

        @NotNull(message = "La hora de fin es obligatoria")
        LocalTime horaFin) {
}

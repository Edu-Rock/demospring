package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Disponibilidad publica de una cancha en una fecha.
 * No expone datos del cliente (nombre/telefono), solo los bloques horarios.
 */
public record DisponibilidadResponse(
        Long idCancha,
        String canchaNombre,
        String estadoCancha,
        Double precioHora,
        LocalDate fecha,
        LocalTime horaApertura,
        LocalTime horaCierre,
        List<Bloque> ocupados,
        List<Bloque> libres) {

    /** Intervalo [horaInicio, horaFin). */
    public record Bloque(LocalTime horaInicio, LocalTime horaFin) {
    }
}

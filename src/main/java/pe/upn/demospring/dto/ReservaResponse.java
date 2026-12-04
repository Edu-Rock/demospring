package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import pe.upn.demospring.entity.Reserva;

public record ReservaResponse(
        Long id,
        Long idCancha,
        String canchaNombre,
        String clienteNombre,
        String clienteTelefono,
        LocalDate fechaReserva,
        LocalTime horaInicio,
        LocalTime horaFin,
        Double totalPago,
        String estadoReserva,
        /** YAPE, EFECTIVO o null si todavia no se pago. */
        String metodoPago,
        /** Codigo para el check-in (ej. CG-7KX9M2). */
        String codigo,
        /** Momento del check-in, o null si el cliente todavia no llega. */
        LocalDateTime fechaAsistencia,
        /** null = reserva normal; "TORNEO" = horario de un partido de campeonato. */
        String origen) {

    public static ReservaResponse de(Reserva r) {
        return new ReservaResponse(
                r.getId(),
                r.getCancha().getId(),
                r.getCancha().getNombre(),
                r.getClienteNombre(),
                r.getClienteTelefono(),
                r.getFechaReserva(),
                r.getHoraInicio(),
                r.getHoraFin(),
                r.getTotalPago(),
                r.getEstadoReserva(),
                r.getMetodoPago() == null ? null : r.getMetodoPago().name(),
                r.getCodigo(),
                r.getFechaAsistencia(),
                r.getOrigen());
    }
}
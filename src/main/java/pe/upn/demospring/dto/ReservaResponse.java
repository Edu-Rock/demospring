package pe.upn.demospring.dto;

import java.time.LocalDate;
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
        String metodoPago) {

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
                r.getMetodoPago() == null ? null : r.getMetodoPago().name());
    }
}
package pe.upn.demospring.dto;

/**
 * Resultado de un intento de pago.
 * @param aprobado true si el pago se acredito (la reserva queda CONFIRMADA)
 * @param estado   status de Mercado Pago (approved, rejected, in_process)
 * @param detalle  status_detail de Mercado Pago (ej. accredited, cc_rejected_call_for_authorize)
 * @param mensaje  explicacion en espanol para mostrar al cliente
 * @param reserva  la reserva actualizada
 */
public record PagoResponse(
        boolean aprobado,
        String estado,
        String detalle,
        String mensaje,
        String idPagoMercadoPago,
        ReservaResponse reserva) {
}
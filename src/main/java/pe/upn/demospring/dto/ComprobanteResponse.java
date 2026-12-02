package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Comprobante de pago (recibo interno) de una reserva pagada con Yape o en efectivo.
 * No reemplaza a una boleta de venta electronica de SUNAT.
 *
 * @param numero        serie y correlativo, ej. R001-00000012 (sale del id del pago aprobado)
 * @param fechaEmision  fecha y hora en que se aprobo el pago
 * @param horas         horas alquiladas (ej. 1.5)
 * @param precioHora    precio por hora cobrado (total / horas), aunque luego cambie el precio de la cancha
 * @param metodoPago    YAPE o EFECTIVO
 * @param idOperacion   numero de operacion de Mercado Pago (null en efectivo)
 * @param estadoReserva estado actual de la reserva (CONFIRMADA o CANCELADA si se anulo despues del pago)
 * @param codigoReserva codigo para el check-in en el recinto (ej. CG-7KX9M2), va en el QR del recibo
 */
public record ComprobanteResponse(
        String numero,
        LocalDateTime fechaEmision,
        Long idReserva,
        String clienteNombre,
        String clienteEmail,
        String clienteTelefono,
        String canchaNombre,
        LocalDate fechaReserva,
        LocalTime horaInicio,
        LocalTime horaFin,
        double horas,
        double precioHora,
        double total,
        String metodoPago,
        String idOperacion,
        String estadoReserva,
        String codigoReserva) {
}
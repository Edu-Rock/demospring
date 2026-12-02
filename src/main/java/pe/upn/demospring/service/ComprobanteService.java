package pe.upn.demospring.service;

import java.time.Duration;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.entity.Pago;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.PagoRepository;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Comprobante de pago (recibo interno) de una reserva ya pagada con Yape o en efectivo.
 * - El cliente solo puede ver el comprobante de SUS reservas.
 * - El administrador puede ver el de cualquier reserva.
 * El numero sale del id del pago aprobado (serie R001), asi es unico y correlativo sin otra tabla.
 */
@Service
@Transactional(readOnly = true)
public class ComprobanteService {
    public static final String SERIE = "R001";
    private static final String APROBADO = "approved";

    private final ReservaRepository reservaRepository;
    private final PagoRepository pagoRepository;

    public ComprobanteService(ReservaRepository reservaRepository, PagoRepository pagoRepository) {
        this.reservaRepository = reservaRepository;
        this.pagoRepository = pagoRepository;
    }

    /** GET /api/mis-reservas/{id}/comprobante */
    public ComprobanteResponse deCliente(String email, Long idReserva) {
        String correo = email.trim().toLowerCase(Locale.ROOT);
        Reserva reserva = reservaRepository.findById(idReserva)
                .filter(r -> r.getUsuario() != null && r.getUsuario().getEmail().equals(correo))
                .orElseThrow(() -> new ResourceNotFoundException("No tienes una reserva con id " + idReserva));
        return armar(reserva);
    }

    /** GET /api/reservas/{id}/comprobante (solo ADMIN) */
    public ComprobanteResponse deReserva(Long idReserva) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la reserva con id " + idReserva));
        return armar(reserva);
    }

    /** R001-00000012 */
    public static String numero(Long idPago) {
        return SERIE + "-" + String.format("%08d", idPago);
    }

    private ComprobanteResponse armar(Reserva reserva) {
        Pago pago = pagoRepository.findFirstByReservaIdAndEstadoOrderByFechaDesc(reserva.getId(), APROBADO)
                .orElseThrow(() -> new ResourceNotFoundException("La reserva #" + reserva.getId()
                        + " todavia no tiene un pago registrado: el comprobante se emite cuando se paga"));

        double horas = Duration.between(reserva.getHoraInicio(), reserva.getHoraFin()).toMinutes() / 60.0;
        double total = pago.getMonto();
        double precioHora = horas > 0 ? redondear(total / horas) : total;
        String email = reserva.getUsuario() != null ? reserva.getUsuario().getEmail() : null;

        return new ComprobanteResponse(
                numero(pago.getId()),
                pago.getFecha(),
                reserva.getId(),
                reserva.getClienteNombre(),
                email,
                reserva.getClienteTelefono(),
                reserva.getCancha().getNombre(),
                reserva.getFechaReserva(),
                reserva.getHoraInicio(),
                reserva.getHoraFin(),
                horas,
                precioHora,
                total,
                pago.getMetodo().name(),
                pago.getIdExterno(),
                reserva.getEstadoReserva(),
                reserva.getCodigo());
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
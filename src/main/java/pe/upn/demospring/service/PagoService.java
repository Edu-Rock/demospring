package pe.upn.demospring.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.PagoResponse;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.entity.EstadoReserva;
import pe.upn.demospring.entity.MetodoPago;
import pe.upn.demospring.entity.Pago;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.pago.MensajesYape;
import pe.upn.demospring.pago.PasarelaPagos;
import pe.upn.demospring.pago.ResultadoPago;
import pe.upn.demospring.repository.PagoRepository;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Pagos de reservas (fase 6).
 * - Yape: el cliente paga SU reserva PENDIENTE desde la web. El monto sale de la reserva (backend), nunca del navegador.
 * - Efectivo: el administrador registra que cobro en el recinto.
 * Cada intento queda guardado en la tabla pagos (aprobado o rechazado).
 */
@Service
@Transactional
public class PagoService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    private final ReservaRepository reservaRepository;
    private final PagoRepository pagoRepository;
    private final PasarelaPagos pasarela;

    public PagoService(ReservaRepository reservaRepository, PagoRepository pagoRepository, PasarelaPagos pasarela) {
        this.reservaRepository = reservaRepository;
        this.pagoRepository = pagoRepository;
        this.pasarela = pasarela;
    }

    /** POST /api/mis-reservas/{id}/pagar-yape */
    public PagoResponse pagarConYape(String email, Long idReserva, String tokenYape) {
        String correo = email.trim().toLowerCase(Locale.ROOT);
        // Bloqueo pesimista: si llegan dos clics a la vez, el segundo espera y luego ve la reserva ya pagada
        Reserva reserva = reservaRepository.buscarPorIdConBloqueo(idReserva)
                .filter(r -> r.getUsuario() != null && r.getUsuario().getEmail().equals(correo))
                .orElseThrow(() -> new ResourceNotFoundException("No tienes una reserva con id " + idReserva));
        validarQueSePuedeCobrar(reserva);

        String descripcion = "Reserva #" + reserva.getId() + " - " + reserva.getCancha().getNombre() + " - "
                + reserva.getFechaReserva() + " " + reserva.getHoraInicio() + "-" + reserva.getHoraFin();
        String idempotencia = "reserva-" + reserva.getId() + "-" + UUID.nameUUIDFromBytes(tokenYape.getBytes());

        ResultadoPago resultado = pasarela.cobrarYape(tokenYape.trim(), reserva.getTotalPago(), correo, descripcion,
                String.valueOf(reserva.getId()), idempotencia);

        pagoRepository.save(new Pago(reserva, MetodoPago.YAPE, reserva.getTotalPago(), texto(resultado.estado()),
                resultado.detalle(), resultado.idExterno(), LocalDateTime.now(ZONA_PERU)));
        if (resultado.aprobado()) {
            reserva.registrarPago(MetodoPago.YAPE);
            reservaRepository.save(reserva);
        }
        return new PagoResponse(resultado.aprobado(), resultado.estado(), resultado.detalle(),
                MensajesYape.mensaje(resultado), resultado.idExterno(), ReservaResponse.de(reserva));
    }

    /** POST /api/reservas/{id}/pago-efectivo (solo ADMIN): cobro en el recinto. */
    public ReservaResponse registrarEfectivo(Long idReserva) {
        Reserva reserva = reservaRepository.buscarPorIdConBloqueo(idReserva)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la reserva con id " + idReserva));
        if (EstadoReserva.CANCELADA.name().equalsIgnoreCase(reserva.getEstadoReserva())) {
            throw new IllegalStateException("La reserva #" + idReserva + " esta cancelada: no se puede cobrar");
        }
        if (reserva.getMetodoPago() != null) {
            throw new IllegalStateException("La reserva #" + idReserva + " ya fue pagada con " + reserva.getMetodoPago());
        }
        pagoRepository.save(new Pago(reserva, MetodoPago.EFECTIVO, reserva.getTotalPago(), "approved", "efectivo",
                null, LocalDateTime.now(ZONA_PERU)));
        reserva.registrarPago(MetodoPago.EFECTIVO);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    private void validarQueSePuedeCobrar(Reserva reserva) {
        if (reserva.getMetodoPago() != null) {
            throw new IllegalStateException("La reserva #" + reserva.getId() + " ya esta pagada");
        }
        if (!EstadoReserva.PENDIENTE.name().equalsIgnoreCase(reserva.getEstadoReserva())) {
            throw new IllegalStateException("Solo se pueden pagar reservas pendientes (la reserva #" + reserva.getId()
                    + " esta " + reserva.getEstadoReserva() + ")");
        }
        if (!LocalDateTime.of(reserva.getFechaReserva(), reserva.getHoraInicio()).isAfter(LocalDateTime.now(ZONA_PERU))) {
            throw new IllegalStateException("No se puede pagar una reserva que ya empezo o ya paso");
        }
    }

    private static String texto(String estado) {
        return estado == null || estado.isBlank() ? "rejected" : estado;
    }
}
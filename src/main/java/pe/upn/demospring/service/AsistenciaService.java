package pe.upn.demospring.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.InasistenciasResponse;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.entity.CodigoReserva;
import pe.upn.demospring.entity.EstadoReserva;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Check-in en el recinto con el codigo de la reserva (CG-7KX9M2) y reporte de inasistencias.
 * Reglas del check-in:
 * - La reserva debe estar CONFIRMADA (pagada o registrada por el administrador). PENDIENTE → cobrar primero.
 * - Solo el mismo dia de la reserva.
 * - Una sola vez.
 */
@Service
@Transactional
public class AsistenciaService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final ReservaRepository reservaRepository;

    public AsistenciaService(ReservaRepository reservaRepository) {
        this.reservaRepository = reservaRepository;
    }

    /** GET /api/check-in/{codigo}: datos de la reserva antes de confirmar la llegada. */
    @Transactional(readOnly = true)
    public ReservaResponse buscarPorCodigo(String codigo) {
        return ReservaResponse.de(buscar(codigo));
    }

    /** POST /api/check-in/{codigo}: registra que el cliente llego. */
    public ReservaResponse registrarAsistencia(String codigo) {
        return registrarAsistencia(codigo, LocalDateTime.now(ZONA_PERU));
    }

    /** Igual que el anterior, con la hora indicada (para las pruebas). */
    public ReservaResponse registrarAsistencia(String codigo, LocalDateTime ahora) {
        Reserva reserva = buscar(codigo);
        String estado = reserva.getEstadoReserva();

        if (EstadoReserva.CANCELADA.name().equalsIgnoreCase(estado)) {
            throw new IllegalStateException("La reserva " + reserva.getCodigo() + " esta cancelada");
        }
        if (EstadoReserva.PENDIENTE.name().equalsIgnoreCase(estado)) {
            throw new IllegalStateException("La reserva " + reserva.getCodigo()
                    + " esta pendiente de pago: registra el cobro antes del check-in");
        }
        if (!reserva.getFechaReserva().equals(ahora.toLocalDate())) {
            throw new IllegalStateException("La reserva " + reserva.getCodigo() + " es para el "
                    + reserva.getFechaReserva().format(DIA) + ", no para hoy");
        }
        if (reserva.getFechaAsistencia() != null) {
            throw new IllegalStateException("La asistencia de la reserva " + reserva.getCodigo()
                    + " ya se registro a las " + reserva.getFechaAsistencia().format(HORA));
        }

        reserva.registrarAsistencia(ahora.withNano(0));
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /** GET /api/reportes/inasistencias?desde=&hasta= */
    @Transactional(readOnly = true)
    public InasistenciasResponse inasistencias(LocalDate desde, LocalDate hasta) {
        return inasistencias(desde, hasta, LocalDateTime.now(ZONA_PERU));
    }

    /** Igual que el anterior, con la hora indicada (para las pruebas). */
    @Transactional(readOnly = true)
    public InasistenciasResponse inasistencias(LocalDate desde, LocalDate hasta, LocalDateTime ahora) {
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        List<Reserva> terminadas = reservaRepository.buscarConfirmadasConCodigo(desde, hasta).stream()
                .filter(r -> !LocalDateTime.of(r.getFechaReserva(), r.getHoraFin()).isAfter(ahora))
                .toList();
        List<ReservaResponse> faltaron = terminadas.stream()
                .filter(r -> r.getFechaAsistencia() == null)
                .map(ReservaResponse::de)
                .toList();

        int total = terminadas.size();
        int inasistencias = faltaron.size();
        double porcentaje = total == 0 ? 0.0 : Math.round(inasistencias * 1000.0 / total) / 10.0;
        return new InasistenciasResponse(desde, hasta, total, total - inasistencias, inasistencias, porcentaje,
                faltaron);
    }

    /**
     * Da codigo a las reservas de hoy en adelante creadas antes de esta version
     * (las nuevas ya nacen con codigo). Se llama una vez al arrancar el backend.
     * @return cuantas reservas recibieron codigo
     */
    public int asignarCodigosFaltantes() {
        List<Reserva> sinCodigo = reservaRepository.buscarSinCodigoDesde(LocalDate.now(ZONA_PERU));
        sinCodigo.forEach(r -> r.asignarCodigo(CodigoReserva.generar()));
        reservaRepository.saveAll(sinCodigo);
        return sinCodigo.size();
    }

    private Reserva buscar(String codigo) {
        String normalizado = CodigoReserva.normalizar(codigo);
        return reservaRepository.buscarPorCodigo(normalizado)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe una reserva con el codigo " + normalizado));
    }
}

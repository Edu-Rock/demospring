package pe.upn.demospring.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CambioEstadoCanchaResponse;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.entity.Cancha;
import pe.upn.demospring.entity.EstadoCancha;
import pe.upn.demospring.entity.Modalidad;
import pe.upn.demospring.entity.ServicioCancha;
import pe.upn.demospring.evento.CanchaEstadoCambiadoEvento;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CanchaRepository;
import pe.upn.demospring.repository.ReservaRepository;

@Service
@Transactional
public class CanchaService {
    private final CanchaRepository canchaRepository;
    private final ReservaRepository reservaRepository;
    private final ApplicationEventPublisher eventos;

    public CanchaService(CanchaRepository canchaRepository, ReservaRepository reservaRepository,
            ApplicationEventPublisher eventos) {
        this.canchaRepository = canchaRepository;
        this.reservaRepository = reservaRepository;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public PageResponse<CanchaResponse> obtenerCanchas(Pageable pageable) {
        return PageResponse.de(canchaRepository.findAll(pageable).map(CanchaResponse::de));
    }

    @Transactional(readOnly = true)
    public CanchaResponse obtenerCanchaPorId(Long id) {
        return CanchaResponse.de(buscar(id));
    }

    public CanchaResponse crearCancha(CanchaRequest solicitud) {
        Cancha cancha = new Cancha(
                solicitud.nombre().trim(),
                solicitud.tipoGrass().trim(),
                solicitud.precioHora(),
                EstadoCancha.desde(solicitud.estado(), EstadoCancha.DISPONIBLE).name());
        aplicarDetalles(cancha, solicitud);
        return CanchaResponse.de(canchaRepository.save(cancha));
    }

    public CanchaResponse actualizarCancha(Long id, CanchaRequest solicitud) {
        Cancha cancha = buscar(id);
        String estadoAnterior = cancha.getEstado();
        cancha.actualizarDatos(
                solicitud.nombre().trim(),
                solicitud.tipoGrass().trim(),
                solicitud.precioHora(),
                estadoOActual(solicitud.estado(), cancha.getEstado()));
        aplicarDetalles(cancha, solicitud);
        avisarSiCambioDeEstado(cancha, estadoAnterior);
        return CanchaResponse.de(canchaRepository.save(cancha));
    }

    /**
     * PATCH: cambia solo el estado. Si la cancha deja de estar DISPONIBLE, informa cuántas
     * reservas futuras quedan afectadas para que el administrador las revise.
     */
    public CambioEstadoCanchaResponse cambiarEstado(Long id, String estado) {
        Cancha cancha = buscar(id);
        EstadoCancha nuevo = EstadoCancha.desde(estado, null);
        String estadoAnterior = cancha.getEstado();
        cancha.cambiarEstado(nuevo.name());
        avisarSiCambioDeEstado(cancha, estadoAnterior);
        long afectadas = 0;
        if (nuevo != EstadoCancha.DISPONIBLE) {
            ZoneId lima = ZoneId.of("America/Lima");
            afectadas = reservaRepository.contarActivasFuturas(id, LocalDate.now(lima), LocalTime.now(lima));
        }
        return new CambioEstadoCanchaResponse(CanchaResponse.de(canchaRepository.save(cancha)), afectadas);
    }

    /** Aviso automatico en la portada cuando la cancha entra o sale de mantenimiento (AvisosAutomaticos). */
    private void avisarSiCambioDeEstado(Cancha cancha, String estadoAnterior) {
        if (estadoAnterior != null && !estadoAnterior.equalsIgnoreCase(cancha.getEstado())) {
            eventos.publishEvent(new CanchaEstadoCambiadoEvento(cancha.getId(), cancha.getNombre(),
                    estadoAnterior.toUpperCase(), cancha.getEstado()));
        }
    }

    public void eliminarCancha(Long id) {
        Cancha cancha = buscar(id);
        if (reservaRepository.existsByCanchaId(id)) {
            throw new IllegalStateException("No se puede eliminar la cancha porque tiene reservas asociadas");
        }
        canchaRepository.delete(cancha);
    }

    /** Imagen, modalidad y capacidad. Si hay modalidad sin capacidad, usa la de la modalidad (ej. Fútbol 7 = 14). */
    private void aplicarDetalles(Cancha cancha, CanchaRequest solicitud) {
        Modalidad modalidad = Modalidad.desde(solicitud.modalidad());
        Integer capacidad = solicitud.capacidadJugadores();
        if (capacidad == null && modalidad != null) {
            capacidad = modalidad.getJugadores();
        }
        String imagen = solicitud.imagenUrl() == null || solicitud.imagenUrl().isBlank() ? null : solicitud.imagenUrl().trim();
        cancha.actualizarDetalles(imagen, modalidad != null ? modalidad.name() : null, capacidad);
        cancha.actualizarPrecioPunta(solicitud.precioHoraPunta());
        cancha.actualizarServicios(ServicioCancha.aColumna(solicitud.servicios()));
    }

    /** Si no se envia estado, conserva el actual; si se envia, debe ser valido. */
    private String estadoOActual(String estadoSolicitud, String estadoActual) {
        EstadoCancha nuevo = EstadoCancha.desde(estadoSolicitud, null);
        return nuevo != null ? nuevo.name() : estadoActual;
    }

    private Cancha buscar(Long id) {
        return canchaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la cancha con id " + id));
    }
}
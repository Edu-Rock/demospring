package pe.upn.demospring.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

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
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CanchaRepository;
import pe.upn.demospring.repository.ReservaRepository;

@Service
@Transactional
public class CanchaService {
    private final CanchaRepository canchaRepository;
    private final ReservaRepository reservaRepository;

    public CanchaService(CanchaRepository canchaRepository, ReservaRepository reservaRepository) {
        this.canchaRepository = canchaRepository;
        this.reservaRepository = reservaRepository;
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
        cancha.actualizarDatos(
                solicitud.nombre().trim(),
                solicitud.tipoGrass().trim(),
                solicitud.precioHora(),
                estadoOActual(solicitud.estado(), cancha.getEstado()));
        aplicarDetalles(cancha, solicitud);
        return CanchaResponse.de(canchaRepository.save(cancha));
    }

    /**
     * PATCH: cambia solo el estado. Si la cancha deja de estar DISPONIBLE, informa cuántas
     * reservas futuras quedan afectadas para que el administrador las revise.
     */
    public CambioEstadoCanchaResponse cambiarEstado(Long id, String estado) {
        Cancha cancha = buscar(id);
        EstadoCancha nuevo = EstadoCancha.desde(estado, null);
        cancha.cambiarEstado(nuevo.name());
        long afectadas = 0;
        if (nuevo != EstadoCancha.DISPONIBLE) {
            ZoneId lima = ZoneId.of("America/Lima");
            afectadas = reservaRepository.contarActivasFuturas(id, LocalDate.now(lima), LocalTime.now(lima));
        }
        return new CambioEstadoCanchaResponse(CanchaResponse.de(canchaRepository.save(cancha)), afectadas);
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
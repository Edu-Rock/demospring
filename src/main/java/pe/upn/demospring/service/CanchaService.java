package pe.upn.demospring.service;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.entity.Cancha;
import pe.upn.demospring.entity.EstadoCancha;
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
        return CanchaResponse.de(canchaRepository.save(cancha));
    }

    public CanchaResponse actualizarCancha(Long id, CanchaRequest solicitud) {
        Cancha cancha = buscar(id);
        cancha.actualizarDatos(
                solicitud.nombre().trim(),
                solicitud.tipoGrass().trim(),
                solicitud.precioHora(),
                estadoOActual(solicitud.estado(), cancha.getEstado()));
        return CanchaResponse.de(canchaRepository.save(cancha));
    }

    public void eliminarCancha(Long id) {
        Cancha cancha = buscar(id);
        if (reservaRepository.existsByCanchaId(id)) {
            throw new IllegalStateException("No se puede eliminar la cancha porque tiene reservas asociadas");
        }
        canchaRepository.delete(cancha);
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

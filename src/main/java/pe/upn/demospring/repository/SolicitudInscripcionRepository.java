package pe.upn.demospring.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.EstadoSolicitud;
import pe.upn.demospring.entity.SolicitudInscripcion;

public interface SolicitudInscripcionRepository extends JpaRepository<SolicitudInscripcion, Long> {

    /** Mis inscripciones (las mas recientes primero). */
    List<SolicitudInscripcion> findByUsuarioIdOrderByFechaSolicitudDesc(Long idUsuario);

    /** Solicitudes de un campeonato para el administrador. */
    List<SolicitudInscripcion> findByCampeonatoIdOrderByFechaSolicitudDesc(Long idCampeonato);

    List<SolicitudInscripcion> findByCampeonatoIdAndEstadoOrderByFechaSolicitudAsc(Long idCampeonato,
            EstadoSolicitud estado);

    /** Una cuenta solo puede tener una solicitud activa (pendiente o aprobada) por campeonato. */
    boolean existsByCampeonatoIdAndUsuarioIdAndEstadoIn(Long idCampeonato, Long idUsuario,
            Collection<EstadoSolicitud> estados);

    /** El nombre no puede repetirse con otra solicitud que espera aprobacion. */
    boolean existsByCampeonatoIdAndEstadoAndNombreEquipoIgnoreCase(Long idCampeonato, EstadoSolicitud estado,
            String nombreEquipo);
}
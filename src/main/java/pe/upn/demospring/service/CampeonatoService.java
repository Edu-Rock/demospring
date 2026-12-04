package pe.upn.demospring.service;

import java.util.List;
import java.util.Objects;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.entity.Campeonato;
import pe.upn.demospring.entity.EstadoCampeonato;
import pe.upn.demospring.entity.ModoInscripcion;
import pe.upn.demospring.entity.Partido;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.evento.CampeonatoCreadoEvento;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CampeonatoRepository;
import pe.upn.demospring.repository.EquipoRepository;
import pe.upn.demospring.repository.PartidoRepository;
import pe.upn.demospring.repository.ReservaRepository;

@Service
@Transactional
public class CampeonatoService {
    private final CampeonatoRepository campeonatoRepository;
    private final EquipoRepository equipoRepository;
    private final PartidoRepository partidoRepository;
    private final ReservaRepository reservaRepository;
    private final ApplicationEventPublisher eventos;

    public CampeonatoService(CampeonatoRepository campeonatoRepository, EquipoRepository equipoRepository,
            PartidoRepository partidoRepository, ReservaRepository reservaRepository,
            ApplicationEventPublisher eventos) {
        this.campeonatoRepository = campeonatoRepository;
        this.equipoRepository = equipoRepository;
        this.partidoRepository = partidoRepository;
        this.reservaRepository = reservaRepository;
        this.eventos = eventos;
    }

    @Transactional(readOnly = true)
    public PageResponse<CampeonatoResponse> obtenerCampeonatos(Pageable pageable) {
        return PageResponse.de(campeonatoRepository.findAll(pageable).map(CampeonatoResponse::de));
    }

    @Transactional(readOnly = true)
    public CampeonatoResponse obtenerCampeonatoPorId(Long id) {
        return CampeonatoResponse.de(buscar(id));
    }

    public CampeonatoResponse crearCampeonato(CampeonatoRequest solicitud) {
        validarFechas(solicitud);
        Campeonato campeonato = new Campeonato(
                solicitud.nombre().trim(),
                solicitud.fechaInicio(),
                solicitud.fechaFin(),
                solicitud.premio(),
                // Un campeonato nuevo empieza abierto a inscripciones
                EstadoCampeonato.desde(solicitud.estado(), EstadoCampeonato.INSCRIPCIONES).name());
        campeonato.cambiarModoInscripcion(ModoInscripcion.desde(solicitud.modoInscripcion(), ModoInscripcion.APROBACION));
        Campeonato guardado = campeonatoRepository.save(campeonato);
        // Aviso automatico en la portada (lo publica AvisosAutomaticos)
        if (EstadoCampeonato.INSCRIPCIONES.name().equals(guardado.getEstado())) {
            eventos.publishEvent(new CampeonatoCreadoEvento(guardado.getId(), guardado.getNombre(),
                    guardado.getFechaInicio(), guardado.getPremio()));
        }
        return CampeonatoResponse.de(guardado);
    }

    public CampeonatoResponse actualizarCampeonato(Long id, CampeonatoRequest solicitud) {
        validarFechas(solicitud);
        Campeonato campeonato = buscar(id);
        String estado = estadoOActual(solicitud.estado(), campeonato.getEstado());
        if (EstadoCampeonato.INSCRIPCIONES.name().equals(estado) && partidoRepository.existsByCampeonatoId(id)) {
            throw new IllegalStateException("No se pueden reabrir las inscripciones: el fixture ya fue generado");
        }
        campeonato.actualizarDatos(
                solicitud.nombre().trim(),
                solicitud.fechaInicio(),
                solicitud.fechaFin(),
                solicitud.premio(),
                estado);
        campeonato.cambiarModoInscripcion(
                ModoInscripcion.desde(solicitud.modoInscripcion(), campeonato.getModoInscripcion()));
        return CampeonatoResponse.de(campeonatoRepository.save(campeonato));
    }

    /**
     * PATCH: el único cambio manual de estado permitido es CANCELADO.
     * INSCRIPCIONES → EN_CURSO (fixture) y EN_CURSO → FINALIZADO (final) los hace el sistema.
     */
    public CampeonatoResponse cambiarEstado(Long id, String estado) {
        Campeonato campeonato = buscar(id);
        EstadoCampeonato nuevo = EstadoCampeonato.desde(estado, null);
        if (nuevo != EstadoCampeonato.CANCELADO) {
            throw new IllegalArgumentException("Solo se puede cambiar manualmente a CANCELADO: "
                    + "los demas estados los asigna el sistema (fixture y final)");
        }
        if (EstadoCampeonato.FINALIZADO.name().equals(campeonato.getEstado())) {
            throw new IllegalStateException("Un campeonato FINALIZADO no se puede cancelar");
        }
        campeonato.cambiarEstado(nuevo.name());
        return CampeonatoResponse.de(campeonatoRepository.save(campeonato));
    }

    /** Elimina el campeonato con todo lo que depende de él (partidos y goles, equipos y jugadores). */
    public void eliminarCampeonato(Long id) {
        Campeonato campeonato = buscar(id);
        List<Partido> partidos = partidoRepository.findByCampeonatoId(id);
        // Mejora 4: los horarios reservados para sus partidos quedan libres
        List<Reserva> horarios = partidos.stream().map(Partido::getReserva).filter(Objects::nonNull).toList();
        partidoRepository.deleteAll(partidos);
        partidoRepository.flush();
        reservaRepository.deleteAll(horarios);
        reservaRepository.flush();
        equipoRepository.deleteAll(equipoRepository.findByCampeonatoIdOrderByNombreAsc(id));
        equipoRepository.flush();
        campeonatoRepository.delete(campeonato);
    }

    /** Si no se envia estado, conserva el actual; si se envia, debe ser valido. */
    private String estadoOActual(String estadoSolicitud, String estadoActual) {
        EstadoCampeonato nuevo = EstadoCampeonato.desde(estadoSolicitud, null);
        return nuevo != null ? nuevo.name() : estadoActual;
    }

    private Campeonato buscar(Long id) {
        return campeonatoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el campeonato con id " + id));
    }

    private void validarFechas(CampeonatoRequest solicitud) {
        if (solicitud.fechaFin() != null && solicitud.fechaFin().isBefore(solicitud.fechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }
}
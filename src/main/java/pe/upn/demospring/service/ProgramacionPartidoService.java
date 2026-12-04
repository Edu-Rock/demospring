package pe.upn.demospring.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.ProgramacionRequest;
import pe.upn.demospring.entity.Campeonato;
import pe.upn.demospring.entity.EstadoCampeonato;
import pe.upn.demospring.entity.Partido;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.PartidoRepository;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Mejora 4: la cancha se ve ocupada durante el torneo.
 * Programar un partido = reservar su cancha y horario con una reserva de origen TORNEO:
 * - La disponibilidad publica muestra ese bloque como "Ocupada por torneo".
 * - Nadie mas puede reservarlo: aplica la misma validacion de cruces (409) que una reserva normal.
 * - Reprogramar libera el horario anterior; quitar la programacion lo libera del todo.
 */
@Service
@Transactional
public class ProgramacionPartidoService {
    private final PartidoRepository partidoRepository;
    private final ReservaRepository reservaRepository;
    private final ReservaService reservaService;

    public ProgramacionPartidoService(PartidoRepository partidoRepository, ReservaRepository reservaRepository,
            ReservaService reservaService) {
        this.partidoRepository = partidoRepository;
        this.reservaRepository = reservaRepository;
        this.reservaService = reservaService;
    }

    /** PUT /api/partidos/{id}/programacion */
    public PartidoResponse programar(Long idPartido, ProgramacionRequest solicitud) {
        Partido partido = buscar(idPartido);
        validarQueSePuedeProgramar(partido);

        // Reprogramar: primero se libera el horario anterior (si el nuevo falla, la transaccion lo devuelve)
        liberar(partido);

        Reserva bloque = reservaService.crearReservaDeTorneo(solicitud.idCancha(), descripcion(partido),
                solicitud.fecha(), solicitud.horaInicio(), solicitud.horaFin());
        partido.programar(bloque);
        return PartidoResponse.de(partidoRepository.save(partido));
    }

    /** DELETE /api/partidos/{id}/programacion: el horario vuelve a quedar libre. */
    public PartidoResponse quitarProgramacion(Long idPartido) {
        Partido partido = buscar(idPartido);
        if (partido.jugado()) {
            throw new IllegalStateException("El partido ya se jugo: no se puede quitar su horario");
        }
        liberar(partido);
        return PartidoResponse.de(partidoRepository.save(partido));
    }

    /** "Copa Verano: Halcones vs Real Barrio" (se guarda como nombre de la reserva; es informacion publica). */
    static String descripcion(Partido partido) {
        String texto = partido.getCampeonato().getNombre() + ": " + partido.getEquipoLocal().getNombre()
                + " vs " + partido.getEquipoVisitante().getNombre();
        return texto.length() <= 100 ? texto : texto.substring(0, 97) + "...";
    }

    private void validarQueSePuedeProgramar(Partido partido) {
        if (partido.jugado()) {
            throw new IllegalStateException("El partido ya se jugo: no se puede cambiar su horario");
        }
        Campeonato campeonato = partido.getCampeonato();
        String estado = campeonato.getEstado();
        if (EstadoCampeonato.FINALIZADO.name().equalsIgnoreCase(estado)
                || EstadoCampeonato.CANCELADO.name().equalsIgnoreCase(estado)) {
            throw new IllegalStateException("El campeonato esta " + estado + ": no se pueden programar partidos");
        }
    }

    private void liberar(Partido partido) {
        Reserva anterior = partido.getReserva();
        if (anterior != null) {
            partido.programar(null);
            partidoRepository.saveAndFlush(partido);
            reservaRepository.delete(anterior);
            reservaRepository.flush();
        }
    }

    private Partido buscar(Long idPartido) {
        return partidoRepository.findById(idPartido)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el partido con id " + idPartido));
    }
}

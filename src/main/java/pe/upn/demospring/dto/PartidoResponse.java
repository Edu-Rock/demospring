package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import pe.upn.demospring.entity.Equipo;
import pe.upn.demospring.entity.Partido;
import pe.upn.demospring.entity.Reserva;

public record PartidoResponse(
        Long id,
        Long idCampeonato,
        String fase,
        String grupo,
        Integer jornada,
        Integer llave,
        Long idLocal,
        String local,
        Long idVisitante,
        String visitante,
        Integer golesLocal,
        Integer golesVisitante,
        Integer penalesLocal,
        Integer penalesVisitante,
        String estado,
        Long idGanador,
        String ganador,
        List<GolResponse> goles,
        /** Cancha y horario del partido (mejora 4); null si aun no se programa. */
        Long idCancha,
        String cancha,
        LocalDate fecha,
        LocalTime horaInicio,
        LocalTime horaFin) {

    public static PartidoResponse de(Partido p) {
        Equipo ganador = p.ganador();
        Reserva r = p.getReserva();
        return new PartidoResponse(
                p.getId(),
                p.getCampeonato().getId(),
                p.getFase().name(),
                p.getGrupo(),
                p.getJornada(),
                p.getLlave(),
                p.getEquipoLocal().getId(),
                p.getEquipoLocal().getNombre(),
                p.getEquipoVisitante().getId(),
                p.getEquipoVisitante().getNombre(),
                p.getGolesLocal(),
                p.getGolesVisitante(),
                p.getPenalesLocal(),
                p.getPenalesVisitante(),
                p.getEstado().name(),
                ganador != null ? ganador.getId() : null,
                ganador != null ? ganador.getNombre() : null,
                p.getGoles().stream().map(GolResponse::de).toList(),
                r != null ? r.getCancha().getId() : null,
                r != null ? r.getCancha().getNombre() : null,
                r != null ? r.getFechaReserva() : null,
                r != null ? r.getHoraInicio() : null,
                r != null ? r.getHoraFin() : null);
    }
}

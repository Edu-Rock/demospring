package pe.upn.demospring.dto;

import java.util.List;

import pe.upn.demospring.entity.Equipo;
import pe.upn.demospring.entity.Partido;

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
        List<GolResponse> goles) {

    public static PartidoResponse de(Partido p) {
        Equipo ganador = p.ganador();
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
                p.getGoles().stream().map(GolResponse::de).toList());
    }
}

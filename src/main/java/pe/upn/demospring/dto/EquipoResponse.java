package pe.upn.demospring.dto;

import java.util.List;

import pe.upn.demospring.entity.Equipo;

public record EquipoResponse(
        Long id,
        Long idCampeonato,
        String nombre,
        String delegado,
        String telefono,
        String grupo,
        List<JugadorResponse> jugadores) {

    public static EquipoResponse de(Equipo e) {
        return new EquipoResponse(e.getId(), e.getCampeonato().getId(), e.getNombre(), e.getDelegado(),
                e.getTelefono(), e.getGrupo(), e.getJugadores().stream().map(JugadorResponse::de).toList());
    }
}

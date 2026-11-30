package pe.upn.demospring.dto;

import pe.upn.demospring.entity.Gol;

public record GolResponse(Long idJugador, String jugador, Long idEquipo, Integer cantidad) {

    public static GolResponse de(Gol g) {
        return new GolResponse(g.getJugador().getId(), g.getJugador().getNombre(),
                g.getJugador().getEquipo().getId(), g.getCantidad());
    }
}

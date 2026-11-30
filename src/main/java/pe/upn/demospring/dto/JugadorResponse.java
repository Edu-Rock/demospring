package pe.upn.demospring.dto;

import pe.upn.demospring.entity.Jugador;

public record JugadorResponse(Long id, String nombre, Integer numeroCamiseta) {

    public static JugadorResponse de(Jugador j) {
        return new JugadorResponse(j.getId(), j.getNombre(), j.getNumeroCamiseta());
    }
}

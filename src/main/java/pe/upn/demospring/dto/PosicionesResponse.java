package pe.upn.demospring.dto;

import java.util.List;

/** Tabla de posiciones de un grupo. "clasificado" marca a los 2 primeros. */
public record PosicionesResponse(String grupo, List<Fila> filas) {

    public record Fila(
            int posicion,
            Long idEquipo,
            String equipo,
            int pj,
            int pg,
            int pe,
            int pp,
            int gf,
            int gc,
            int dg,
            int pts,
            boolean clasificado) {
    }
}

package pe.upn.demospring.dto;

import java.time.LocalDate;

import pe.upn.demospring.entity.Campeonato;

public record CampeonatoResponse(
        Long id,
        String nombre,
        LocalDate fechaInicio,
        LocalDate fechaFin,
        Double premio,
        String estado,
        String campeon,
        /** APROBACION o DIRECTA (inscripcion en linea). */
        String modoInscripcion) {

    public static CampeonatoResponse de(Campeonato c) {
        return new CampeonatoResponse(c.getId(), c.getNombre(), c.getFechaInicio(), c.getFechaFin(),
                c.getPremio(), c.getEstado(), c.getCampeon(), c.getModoInscripcion().name());
    }
}
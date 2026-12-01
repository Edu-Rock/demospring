package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import pe.upn.demospring.entity.Comunicado;

public record ComunicadoResponse(
        Long id,
        String titulo,
        String contenido,
        String tipo,
        boolean fijado,
        boolean automatico,
        LocalDateTime fechaPublicacion,
        LocalDate venceEl,
        String enlace,
        boolean vigente) {

    public static ComunicadoResponse de(Comunicado c, LocalDate hoy) {
        return new ComunicadoResponse(c.getId(), c.getTitulo(), c.getContenido(), c.getTipo().name(), c.isFijado(),
                c.isAutomatico(), c.getFechaPublicacion(), c.getVenceEl(), c.getEnlace(), c.vigente(hoy));
    }
}
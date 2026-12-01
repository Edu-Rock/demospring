package pe.upn.demospring.dto;

import java.time.LocalDateTime;
import java.util.List;

import pe.upn.demospring.entity.SolicitudInscripcion;

public record SolicitudInscripcionResponse(
        Long id,
        Long idCampeonato,
        String campeonatoNombre,
        String nombreEquipo,
        String delegado,
        String telefono,
        /** Correo de la cuenta que la envio. */
        String correo,
        List<JugadorRequest> jugadores,
        /** PENDIENTE, APROBADA, RECHAZADA o RETIRADA. */
        String estado,
        String motivoRechazo,
        Long idEquipo,
        LocalDateTime fechaSolicitud,
        LocalDateTime fechaRespuesta) {

    public static SolicitudInscripcionResponse de(SolicitudInscripcion s) {
        return new SolicitudInscripcionResponse(s.getId(), s.getCampeonato().getId(), s.getCampeonato().getNombre(),
                s.getNombreEquipo(), s.getDelegado(), s.getTelefono(), s.getUsuario().getEmail(),
                s.getJugadores().stream().map(j -> new JugadorRequest(j.getNombre(), j.getNumeroCamiseta())).toList(),
                s.getEstado().name(), s.getMotivoRechazo(), s.getIdEquipo(), s.getFechaSolicitud(), s.getFechaRespuesta());
    }
}
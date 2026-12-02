package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de inasistencias: reservas CONFIRMADAS cuyo horario ya termino.
 * Solo cuenta reservas con codigo (las creadas desde que existe el check-in).
 *
 * @param reservasTerminadas     reservas confirmadas cuyo horario ya termino
 * @param asistidas              de esas, cuantas tuvieron check-in
 * @param inasistencias          de esas, cuantas no tuvieron check-in
 * @param porcentajeInasistencia inasistencias / terminadas x 100 (0 si no hay reservas)
 * @param detalle                reservas sin check-in, de la mas antigua a la mas reciente
 */
public record InasistenciasResponse(
        LocalDate desde,
        LocalDate hasta,
        int reservasTerminadas,
        int asistidas,
        int inasistencias,
        double porcentajeInasistencia,
        List<ReservaResponse> detalle) {
}

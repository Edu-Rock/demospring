package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Disponibilidad publica de una cancha en una fecha.
 * No expone datos del cliente (nombre/telefono), solo los bloques horarios.
 */
public record DisponibilidadResponse(
        Long idCancha,
        String canchaNombre,
        String estadoCancha,
        Double precioHora,
        LocalDate fecha,
        LocalTime horaApertura,
        LocalTime horaCierre,
        List<Bloque> ocupados,
        List<Bloque> libres,
        /** Precio en hora punta (null = siempre el normal). */
        Double precioHoraPunta,
        /** Desde que hora rige el precio de hora punta (ej. 18:00). */
        LocalTime horaPuntaDesde,
        /** true = sabado o domingo: todo el dia es hora punta. */
        boolean puntaTodoElDia) {

    /**
     * Intervalo [horaInicio, horaFin).
     * precio: lo que cuesta ese bloque (solo en los libres; null en los ocupados).
     * motivo: en los ocupados, "RESERVA" o "TORNEO" (null en los libres).
     * detalle: en los de torneo, el campeonato y el partido (ej. "Copa Verano: Halcones vs Real Barrio").
     *          Nunca lleva datos de clientes.
     */
    public record Bloque(LocalTime horaInicio, LocalTime horaFin, Double precio, String motivo, String detalle) {
        public Bloque(LocalTime horaInicio, LocalTime horaFin) {
            this(horaInicio, horaFin, null, null, null);
        }

        public Bloque(LocalTime horaInicio, LocalTime horaFin, Double precio) {
            this(horaInicio, horaFin, precio, null, null);
        }
    }
}

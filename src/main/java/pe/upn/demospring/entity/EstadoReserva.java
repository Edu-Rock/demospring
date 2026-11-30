package pe.upn.demospring.entity;

import java.util.Arrays;

/** Estados validos de una reserva. Se guardan en BD como texto (columna estado_reserva). */
public enum EstadoReserva {
    PENDIENTE,
    CONFIRMADA,
    CANCELADA;

    public static EstadoReserva desde(String valor, EstadoReserva porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de reserva invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}

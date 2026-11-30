package pe.upn.demospring.entity;

import java.util.Arrays;

/** Estados validos de una cancha. Se guardan en BD como texto (columna estado). */
public enum EstadoCancha {
    DISPONIBLE,
    MANTENIMIENTO,
    INACTIVA;

    /**
     * Convierte el texto recibido (sin importar mayusculas/espacios) al estado.
     * Si viene vacio devuelve el valor por defecto. Si no es valido lanza
     * IllegalArgumentException, que el GlobalExceptionHandler convierte en 400.
     */
    public static EstadoCancha desde(String valor, EstadoCancha porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de cancha invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}

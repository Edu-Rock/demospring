package pe.upn.demospring.entity;

import java.util.Arrays;

/** Estados validos de un campeonato. Se guardan en BD como texto (columna estado). */
public enum EstadoCampeonato {
    INSCRIPCIONES,
    EN_CURSO,
    FINALIZADO,
    CANCELADO;

    public static EstadoCampeonato desde(String valor, EstadoCampeonato porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de campeonato invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}

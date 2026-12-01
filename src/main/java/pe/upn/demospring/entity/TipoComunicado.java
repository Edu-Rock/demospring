package pe.upn.demospring.entity;

import java.util.Arrays;

/** Tipo de comunicado: define el icono y el color en la pagina de inicio. */
public enum TipoComunicado {
    AVISO,
    TORNEO,
    CANCHA,
    PROMOCION;

    public static TipoComunicado desde(String valor, TipoComunicado porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Tipo de comunicado invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}
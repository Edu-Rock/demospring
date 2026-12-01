package pe.upn.demospring.entity;

import java.util.Arrays;

/**
 * Como se inscriben los equipos EN LINEA en un campeonato (lo elige el administrador por campeonato).
 * El administrador siempre puede inscribir equipos directamente desde "Gestionar torneo".
 */
public enum ModoInscripcion {
    /** El cliente envia una solicitud y el administrador la aprueba o la rechaza. */
    APROBACION,
    /** El equipo queda inscrito al instante si hay cupo y el nombre no se repite. */
    DIRECTA;

    public static ModoInscripcion desde(String valor, ModoInscripcion porDefecto) {
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            return valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Modo de inscripcion invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}
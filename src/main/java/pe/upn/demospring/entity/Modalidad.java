package pe.upn.demospring.entity;

import java.util.Arrays;

/**
 * Modalidad de juego de una cancha. Se guarda como texto (columna modalidad).
 * Cada una trae la cantidad de jugadores por defecto (los dos equipos completos).
 */
public enum Modalidad {
    FUTBOL_5(10),
    FUTBOL_6(12),
    FUTBOL_7(14),
    FUTBOL_8(16),
    FUTBOL_9(18),
    FUTBOL_11(22);

    private final int jugadores;

    Modalidad(int jugadores) {
        this.jugadores = jugadores;
    }

    public int getJugadores() {
        return jugadores;
    }

    /** Acepta "FUTBOL_7", "futbol 7" o "Fútbol 7". Vacío → null. Inválido → 400. */
    public static Modalidad desde(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.trim().toUpperCase().replace('Ú', 'U').replace(' ', '_');
        try {
            return valueOf(normalizado);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Modalidad invalida: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }
}
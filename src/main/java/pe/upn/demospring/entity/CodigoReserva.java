package pe.upn.demospring.entity;

import java.security.SecureRandom;
import java.util.Locale;

/**
 * Codigo corto de una reserva para el check-in en el recinto, ej. CG-7KX9M2.
 * Usa 32 caracteres faciles de dictar o escribir: sin I, O, 0 ni 1 (no se confunden entre si).
 * Con 6 caracteres hay mas de mil millones de combinaciones; la columna es UNIQUE por si acaso.
 */
public final class CodigoReserva {
    public static final String PREFIJO = "CG-";
    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LARGO = 6;
    private static final SecureRandom AZAR = new SecureRandom();

    private CodigoReserva() {
    }

    /** Codigo nuevo al azar, ej. CG-7KX9M2. */
    public static String generar() {
        StringBuilder codigo = new StringBuilder(PREFIJO);
        for (int i = 0; i < LARGO; i++) {
            codigo.append(ALFABETO.charAt(AZAR.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    /**
     * Acepta lo que escribe el administrador: "cg-7kx9m2", " CG 7KX9M2 " o solo "7KX9M2".
     * Tambien acepta la URL completa del QR (.../admin/check-in?codigo=CG-7KX9M2).
     * Devuelve el codigo en su forma guardada (CG-7KX9M2). Vacio → 400.
     */
    public static String normalizar(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Escribe el codigo de la reserva (ej. CG-7KX9M2)");
        }
        String texto = valor.trim();
        int igual = texto.lastIndexOf('=');
        if (igual >= 0) {
            texto = texto.substring(igual + 1);
        }
        String limpio = texto.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (limpio.startsWith("CG") && limpio.length() == LARGO + 2) {
            limpio = limpio.substring(2);
        }
        return PREFIJO + limpio;
    }
}

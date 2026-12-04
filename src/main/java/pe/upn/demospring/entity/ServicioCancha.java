package pe.upn.demospring.entity;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Servicios que ofrece una cancha (mejora 3). Se guardan juntos en la columna canchas.servicios,
 * separados por coma (ej. "BANOS,ILUMINACION"), en el orden de este enum.
 */
public enum ServicioCancha {
    BANOS,
    VESTUARIOS,
    ESTACIONAMIENTO,
    ILUMINACION,
    QUIOSCO,
    TECHADA;

    /** Acepta "banos", "Baños" o "BANOS". Invalido → 400. */
    public static ServicioCancha desde(String valor) {
        String normalizado = Normalizer.normalize(valor.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replace(' ', '_');
        try {
            return valueOf(normalizado);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Servicio invalido: '" + valor
                    + "'. Valores permitidos: " + Arrays.toString(values()));
        }
    }

    /** Lista del request → texto para la columna, sin repetidos y en orden fijo. null o vacia → null. */
    public static String aColumna(Collection<String> valores) {
        if (valores == null || valores.isEmpty()) {
            return null;
        }
        Set<ServicioCancha> elegidos = new LinkedHashSet<>();
        valores.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(ServicioCancha::desde)
                .sorted()
                .forEach(elegidos::add);
        return elegidos.isEmpty() ? null : String.join(",", elegidos.stream().map(Enum::name).toList());
    }

    /** Texto de la columna → lista para la respuesta. null → lista vacia. */
    public static List<String> deColumna(String columna) {
        if (columna == null || columna.isBlank()) {
            return List.of();
        }
        return Arrays.stream(columna.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }
}

package pe.upn.demospring.torneo;

import java.util.ArrayList;
import java.util.List;

/**
 * Reglas del formato "fase de grupos + eliminatoria" (sin dependencias de Spring/JPA,
 * para poder probarlas de forma aislada).
 *
 * Siempre clasifican los 2 primeros de cada grupo:
 *  8 equipos -> 2 grupos de 4 -> semifinal
 * 10 equipos -> 2 grupos de 5 -> semifinal
 * 12 equipos -> 4 grupos de 3 -> cuartos
 * 14 equipos -> 4 grupos (4,4,3,3) -> cuartos
 * 16 equipos -> 4 grupos de 4 -> cuartos
 */
public final class ReglasTorneo {

    public static final List<Integer> CANTIDADES_PERMITIDAS = List.of(8, 10, 12, 14, 16);
    public static final int MAX_EQUIPOS = 16;
    public static final int PUNTOS_VICTORIA = 3;
    public static final int PUNTOS_EMPATE = 1;

    private ReglasTorneo() {
    }

    /** Tamaño de cada grupo según la cantidad de equipos inscritos. */
    public static int[] tamaniosDeGrupo(int equipos) {
        return switch (equipos) {
            case 8 -> new int[] { 4, 4 };
            case 10 -> new int[] { 5, 5 };
            case 12 -> new int[] { 3, 3, 3, 3 };
            case 14 -> new int[] { 4, 4, 3, 3 };
            case 16 -> new int[] { 4, 4, 4, 4 };
            default -> throw new IllegalStateException("Para generar el fixture se necesitan 8, 10, 12, 14 o 16 equipos "
                    + "inscritos (hay " + equipos + ")");
        };
    }

    /** "A", "B", "C"... */
    public static String letraGrupo(int indice) {
        return String.valueOf((char) ('A' + indice));
    }

    /**
     * Todos contra todos (método del círculo). Devuelve las jornadas; cada jornada es una lista
     * de pares {indiceLocal, indiceVisitante}. Con cantidad impar, un equipo descansa por jornada.
     */
    public static List<List<int[]>> todosContraTodos(int n) {
        if (n < 2) {
            throw new IllegalArgumentException("Un grupo necesita al menos 2 equipos");
        }
        int total = (n % 2 == 0) ? n : n + 1; // -1 = descansa
        List<Integer> rueda = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            rueda.add(i < n ? i : -1);
        }

        List<List<int[]>> jornadas = new ArrayList<>();
        for (int j = 0; j < total - 1; j++) {
            List<int[]> partidos = new ArrayList<>();
            for (int k = 0; k < total / 2; k++) {
                int a = rueda.get(k);
                int b = rueda.get(total - 1 - k);
                if (a != -1 && b != -1) {
                    // alterna localía para que nadie sea siempre local
                    partidos.add((j + k) % 2 == 0 ? new int[] { a, b } : new int[] { b, a });
                }
            }
            jornadas.add(partidos);
            // rota todos menos el primero
            rueda.add(1, rueda.remove(total - 1));
        }
        return jornadas;
    }

    /** Fase con la que empieza la eliminatoria según la cantidad de grupos. */
    public static Fase faseInicialEliminatoria(int grupos) {
        return switch (grupos) {
            case 2 -> Fase.SEMIFINAL;
            case 4 -> Fase.CUARTOS;
            default -> throw new IllegalArgumentException("Cantidad de grupos no soportada: " + grupos);
        };
    }

    /**
     * Cruces de la primera ronda eliminatoria, en orden de llave.
     * Cada cruce es {grupoLocal, posicionLocal, grupoVisitante, posicionVisitante}.
     * Los primeros de grupo quedan en lados opuestos del cuadro.
     */
    public static List<Cruce> crucesIniciales(int grupos) {
        return switch (grupos) {
            case 2 -> List.of(
                    new Cruce("A", 1, "B", 2),
                    new Cruce("B", 1, "A", 2));
            case 4 -> List.of(
                    new Cruce("A", 1, "B", 2),
                    new Cruce("C", 1, "D", 2),
                    new Cruce("B", 1, "A", 2),
                    new Cruce("D", 1, "C", 2));
            default -> throw new IllegalArgumentException("Cantidad de grupos no soportada: " + grupos);
        };
    }

    /** Un cruce de eliminatoria: 1.º de un grupo contra 2.º de otro. */
    public record Cruce(String grupoLocal, int posicionLocal, String grupoVisitante, int posicionVisitante) {
    }
}

package pe.upn.demospring.torneo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calcula la tabla de posiciones de un grupo a partir de los partidos jugados
 * (sin dependencias de Spring/JPA).
 * Orden: puntos, diferencia de goles, goles a favor y, por último, nombre.
 */
public final class TablaPosiciones {

    private TablaPosiciones() {
    }

    /** Equipo del grupo. */
    public record EquipoRef(Long id, String nombre) {
    }

    /** Resultado de un partido jugado. */
    public record Resultado(Long idLocal, Long idVisitante, int golesLocal, int golesVisitante) {
    }

    /** Fila de la tabla (mutable mientras se calcula). */
    public static final class Fila {
        private final Long idEquipo;
        private final String equipo;
        private int pj, pg, pe, pp, gf, gc;

        Fila(Long idEquipo, String equipo) {
            this.idEquipo = idEquipo;
            this.equipo = equipo;
        }

        void sumar(int aFavor, int enContra) {
            pj++;
            gf += aFavor;
            gc += enContra;
            if (aFavor > enContra) {
                pg++;
            } else if (aFavor == enContra) {
                pe++;
            } else {
                pp++;
            }
        }

        public Long getIdEquipo() { return idEquipo; }
        public String getEquipo() { return equipo; }
        public int getPj() { return pj; }
        public int getPg() { return pg; }
        public int getPe() { return pe; }
        public int getPp() { return pp; }
        public int getGf() { return gf; }
        public int getGc() { return gc; }
        public int getDg() { return gf - gc; }
        public int getPts() { return pg * ReglasTorneo.PUNTOS_VICTORIA + pe * ReglasTorneo.PUNTOS_EMPATE; }
    }

    public static List<Fila> calcular(List<EquipoRef> equipos, List<Resultado> resultados) {
        Map<Long, Fila> filas = new LinkedHashMap<>();
        for (EquipoRef e : equipos) {
            filas.put(e.id(), new Fila(e.id(), e.nombre()));
        }
        for (Resultado r : resultados) {
            Fila local = filas.get(r.idLocal());
            Fila visitante = filas.get(r.idVisitante());
            if (local == null || visitante == null) {
                continue; // partido de otro grupo
            }
            local.sumar(r.golesLocal(), r.golesVisitante());
            visitante.sumar(r.golesVisitante(), r.golesLocal());
        }
        List<Fila> tabla = new ArrayList<>(filas.values());
        tabla.sort(Comparator.comparingInt(Fila::getPts).reversed()
                .thenComparing(Comparator.comparingInt(Fila::getDg).reversed())
                .thenComparing(Comparator.comparingInt(Fila::getGf).reversed())
                .thenComparing(Fila::getEquipo, String.CASE_INSENSITIVE_ORDER));
        return tabla;
    }
}

package pe.upn.demospring.torneo;

/** Fases de un campeonato, en orden. Se guardan como texto (columna fase). */
public enum Fase {
    GRUPOS,
    CUARTOS,
    SEMIFINAL,
    FINAL;

    /** Fase eliminatoria que sigue a esta (null después de la final). */
    public Fase siguiente() {
        return switch (this) {
            case GRUPOS -> null;
            case CUARTOS -> SEMIFINAL;
            case SEMIFINAL -> FINAL;
            case FINAL -> null;
        };
    }

    public boolean esEliminatoria() {
        return this != GRUPOS;
    }
}

package pe.upn.demospring.evento;

import java.time.LocalDate;

/** Se publica al crear la primera ronda eliminatoria (fase: CUARTOS, SEMIFINAL o FINAL). */
public record LlavesGeneradasEvento(Long idCampeonato, String nombre, String fase, LocalDate fechaFin) {
}
package pe.upn.demospring.evento;

import java.time.LocalDate;

/** Se publica al sortear los grupos: el campeonato pasa a EN_CURSO. */
public record FixtureGeneradoEvento(Long idCampeonato, String nombre, int equipos, int partidos, LocalDate fechaFin) {
}
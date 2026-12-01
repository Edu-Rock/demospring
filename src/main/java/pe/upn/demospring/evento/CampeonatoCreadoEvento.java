package pe.upn.demospring.evento;

import java.time.LocalDate;

/** Se publica al crear un campeonato (abre inscripciones). */
public record CampeonatoCreadoEvento(Long idCampeonato, String nombre, LocalDate fechaInicio, Double premio) {
}
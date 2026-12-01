package pe.upn.demospring.evento;

/** Se publica cuando se registra el resultado de la final. */
public record CampeonDeclaradoEvento(Long idCampeonato, String nombre, String campeon) {
}
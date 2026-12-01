package pe.upn.demospring.evento;

/** Se publica cuando una cancha cambia de estado (DISPONIBLE, MANTENIMIENTO o INACTIVA). */
public record CanchaEstadoCambiadoEvento(Long idCancha, String nombre, String anterior, String nuevo) {
}
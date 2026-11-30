package pe.upn.demospring.dto;

/**
 * Respuesta del PATCH de estado de una cancha.
 * reservasFuturasAfectadas: reservas activas desde hoy que quedan en una cancha que ya no está DISPONIBLE
 * (el administrador debería revisarlas). Es 0 si la cancha vuelve a DISPONIBLE.
 */
public record CambioEstadoCanchaResponse(CanchaResponse cancha, long reservasFuturasAfectadas) {
}
package pe.upn.demospring.dto;

import pe.upn.demospring.entity.Cancha;

public record CanchaResponse(
        Long id,
        String nombre,
        String tipoGrass,
        Double precioHora,
        String estado,
        String imagenUrl,
        String modalidad,
        Integer capacidadJugadores,
        /** Precio en hora punta; null = siempre el precio normal. */
        Double precioHoraPunta) {

    public static CanchaResponse de(Cancha c) {
        return new CanchaResponse(c.getId(), c.getNombre(), c.getTipoGrass(), c.getPrecioHora(), c.getEstado(),
                c.getImagenUrl(), c.getModalidad(), c.getCapacidadJugadores(), c.getPrecioHoraPunta());
    }
}
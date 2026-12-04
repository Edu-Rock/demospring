package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Resumen público de una cancha en un día (tarjetas de la página de inicio).
 * No expone datos de clientes.
 *
 * @param horasTotales     horas de atención del día (ej. 08:00-23:00 = 15)
 * @param horasReservadas  horas ocupadas por reservas activas
 * @param horasLibres      bloques de 1 hora que todavía se pueden reservar (si es hoy, sin contar los que ya pasaron)
 * @param proximoLibre     primer bloque libre reservable, o null si no queda ninguno
 * @param precioHoraPunta  precio en hora punta, o null si la cancha cobra siempre lo mismo
 */
public record DisponibilidadDiaResponse(
        Long idCancha,
        String nombre,
        String tipoGrass,
        Double precioHora,
        String estado,
        String imagenUrl,
        String modalidad,
        Integer capacidadJugadores,
        LocalDate fecha,
        int horasTotales,
        int horasReservadas,
        int horasLibres,
        LocalTime proximoLibre,
        Double precioHoraPunta) {
}
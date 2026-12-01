package pe.upn.demospring.entity;

/**
 * Roles del sistema.
 * - CLIENTE: entra con su cuenta de Gmail, reserva canchas y ve "Mis reservas".
 * - ADMIN: administra canchas, reservas, campeonatos y reportes.
 *   Es ADMIN el usuario/clave del .env y los Gmail listados en ADMIN_EMAILS.
 */
public enum Rol {
    CLIENTE,
    ADMIN
}
package pe.upn.demospring.dto;

/**
 * Respuesta de los dos logins (usuario/clave y Google).
 * Ademas del token se devuelven los datos para mostrar en el menu (nombre, foto y rol).
 * email y foto son null para el administrador de usuario/clave.
 */
public record TokenResponse(
        String token,
        String tipo,
        long expiraEnSegundos,
        String rol,
        String nombre,
        String email,
        String foto) {
}
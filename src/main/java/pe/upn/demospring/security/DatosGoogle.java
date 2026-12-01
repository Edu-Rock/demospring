package pe.upn.demospring.security;

/** Datos de la persona que Google confirmo en el ID token (correo ya en minusculas). */
public record DatosGoogle(String email, String nombre, String foto) {
}
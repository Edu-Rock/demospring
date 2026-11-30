package pe.upn.demospring.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Inscripción de un equipo con su plantel (la lista de jugadores puede ir vacía). */
public record EquipoRequest(
        @NotBlank(message = "El nombre del equipo es obligatorio")
        @Size(max = 100, message = "El nombre del equipo no puede superar los 100 caracteres")
        String nombre,

        @Size(max = 100, message = "El nombre del delegado no puede superar los 100 caracteres")
        String delegado,

        @Size(max = 20, message = "El telefono no puede superar los 20 caracteres")
        @Pattern(regexp = "^[0-9+ ]*$", message = "El telefono solo admite numeros, espacios y +")
        String telefono,

        @Size(max = 30, message = "Un equipo puede tener como maximo 30 jugadores")
        List<@Valid JugadorRequest> jugadores) {
}

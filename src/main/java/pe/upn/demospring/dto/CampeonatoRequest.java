package pe.upn.demospring.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CampeonatoRequest(
        @NotBlank(message = "El nombre del campeonato es obligatorio")
        @Size(max = 150, message = "El nombre no puede superar los 150 caracteres")
        String nombre,

        @NotNull(message = "La fecha de inicio es obligatoria")
        LocalDate fechaInicio,

        LocalDate fechaFin,

        @PositiveOrZero(message = "El premio no puede ser negativo")
        Double premio,

        @Size(max = 30, message = "El estado no puede superar los 30 caracteres")
        String estado,

        /** Inscripcion en linea: APROBACION (por defecto) o DIRECTA. */
        @Size(max = 20, message = "El modo de inscripcion no puede superar los 20 caracteres")
        String modoInscripcion) {

    /** Compatibilidad: sin modo de inscripcion (se usa APROBACION o se mantiene el actual). */
    public CampeonatoRequest(String nombre, LocalDate fechaInicio, LocalDate fechaFin, Double premio, String estado) {
        this(nombre, fechaInicio, fechaFin, premio, estado, null);
    }
}
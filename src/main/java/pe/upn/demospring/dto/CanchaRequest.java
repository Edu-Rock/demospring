package pe.upn.demospring.dto;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CanchaRequest(
        @NotBlank(message = "El nombre de la cancha es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
        String nombre,

        @NotBlank(message = "El tipo de grass es obligatorio")
        @Size(max = 50, message = "El tipo de grass no puede superar los 50 caracteres")
        String tipoGrass,

        @NotNull(message = "El precio por hora es obligatorio")
        @Positive(message = "El precio por hora debe ser mayor a 0")
        Double precioHora,

        @Size(max = 30, message = "El estado no puede superar los 30 caracteres")
        String estado,

        // ---- Opcionales (fase 3: tarjetas de disponibilidad) ----
        @Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres")
        @Pattern(regexp = "^$|^https?://.+", message = "La imagen debe ser una URL que empiece con http:// o https://")
        String imagenUrl,

        @Size(max = 20, message = "La modalidad no puede superar los 20 caracteres")
        String modalidad,

        @Min(value = 2, message = "La capacidad minima es de 2 jugadores")
        @Max(value = 30, message = "La capacidad maxima es de 30 jugadores")
        Integer capacidadJugadores,

        // ---- Opcional (mejora 2: precio por franja horaria) ----
        @Positive(message = "El precio de hora punta debe ser mayor a 0")
        Double precioHoraPunta,

        // ---- Opcional (mejora 3): BANOS, VESTUARIOS, ESTACIONAMIENTO, ILUMINACION, QUIOSCO, TECHADA ----
        @Size(max = 6, message = "Como maximo 6 servicios")
        List<String> servicios) {

    /** Compatibilidad: la forma anterior (sin detalles) sigue funcionando. */
    public CanchaRequest(String nombre, String tipoGrass, Double precioHora, String estado) {
        this(nombre, tipoGrass, precioHora, estado, null, null, null, null, null);
    }

    /** Compatibilidad: con detalles y sin precio de hora punta. */
    public CanchaRequest(String nombre, String tipoGrass, Double precioHora, String estado,
            String imagenUrl, String modalidad, Integer capacidadJugadores) {
        this(nombre, tipoGrass, precioHora, estado, imagenUrl, modalidad, capacidadJugadores, null, null);
    }

    /** Compatibilidad: con precio de hora punta y sin servicios. */
    public CanchaRequest(String nombre, String tipoGrass, Double precioHora, String estado,
            String imagenUrl, String modalidad, Integer capacidadJugadores, Double precioHoraPunta) {
        this(nombre, tipoGrass, precioHora, estado, imagenUrl, modalidad, capacidadJugadores, precioHoraPunta, null);
    }
}
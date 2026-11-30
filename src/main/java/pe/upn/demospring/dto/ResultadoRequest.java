package pe.upn.demospring.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Resultado de un partido. Los penales solo se envían en eliminatorias que terminaron empatadas.
 * "goles" son los goleadores (opcional): la suma por equipo no puede superar su marcador.
 */
public record ResultadoRequest(
        @NotNull(message = "Los goles del local son obligatorios")
        @Min(value = 0, message = "Los goles no pueden ser negativos")
        @Max(value = 99, message = "Valor de goles no valido")
        Integer golesLocal,

        @NotNull(message = "Los goles del visitante son obligatorios")
        @Min(value = 0, message = "Los goles no pueden ser negativos")
        @Max(value = 99, message = "Valor de goles no valido")
        Integer golesVisitante,

        @Min(value = 0, message = "Los penales no pueden ser negativos")
        Integer penalesLocal,

        @Min(value = 0, message = "Los penales no pueden ser negativos")
        Integer penalesVisitante,

        List<@Valid GolRequest> goles) {
}

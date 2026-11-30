package pe.upn.demospring.exception;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String ruta,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> errores) {
}

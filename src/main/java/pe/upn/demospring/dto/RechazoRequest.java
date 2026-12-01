package pe.upn.demospring.dto;

import jakarta.validation.constraints.Size;

/** Cuerpo de PATCH /api/solicitudes-inscripcion/{id}/rechazar. El motivo es opcional (lo ve el cliente). */
public record RechazoRequest(@Size(max = 200, message = "El motivo no puede superar los 200 caracteres") String motivo) {
}
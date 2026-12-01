package pe.upn.demospring.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de POST /api/mis-reservas/{id}/pagar-yape.
 * Solo viaja el token que genero el SDK de Mercado Pago con el celular y el codigo OTP:
 * el celular, el OTP y el MONTO nunca llegan al backend desde el navegador (el monto lo calcula el backend).
 */
public record PagoYapeRequest(
        @NotBlank(message = "El token de Yape es obligatorio")
        @Size(max = 200, message = "El token de Yape no es valido")
        String token) {
}
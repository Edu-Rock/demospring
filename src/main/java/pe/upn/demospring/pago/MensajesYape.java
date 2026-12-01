package pe.upn.demospring.pago;

import java.util.Map;

/** Traduce el status_detail de Mercado Pago a un mensaje claro para el cliente (con tildes: se muestra tal cual). */
public final class MensajesYape {

    private static final Map<String, String> MENSAJES = Map.of(
            "accredited", "¡Pago aprobado! Tu reserva quedó confirmada.",
            "cc_rejected_call_for_authorize", "Yape no autorizó el pago. Revisa tu app de Yape e inténtalo de nuevo.",
            "cc_amount_rate_limit_exceeded", "El monto supera tu límite diario de Yape. Puedes ampliarlo en tu app o pagar en el recinto.",
            "cc_unsupported_unsupported", "Yape rechazó el pago. Intenta con otro celular o paga en el recinto.",
            "cc_rejected_card_type_not_allowed", "Tu cuenta de Yape no permite este tipo de pago.",
            "cc_rejected_max_attempts", "Superaste el número de intentos permitidos. Espera unos minutos e inténtalo de nuevo.",
            "cc_rejected_bad_filled_security_code", "El código de aprobación es incorrecto o ya venció. Genera uno nuevo en Yape.",
            "cc_rejected_form_error", "Los datos del pago tienen un error. Inténtalo de nuevo.",
            "solicitud_invalida", "El código de aprobación ya se usó o venció. Genera uno nuevo en tu app de Yape.");

    private MensajesYape() {
    }

    public static String mensaje(ResultadoPago resultado) {
        if (resultado.aprobado()) {
            return MENSAJES.get("accredited");
        }
        if ("in_process".equals(resultado.estado()) || "pending".equals(resultado.estado())) {
            return "Tu pago está en revisión. Te avisaremos cuando se confirme.";
        }
        return MENSAJES.getOrDefault(resultado.detalle(),
                "El pago fue rechazado (" + resultado.detalle() + "). Inténtalo de nuevo o paga en el recinto.");
    }
}
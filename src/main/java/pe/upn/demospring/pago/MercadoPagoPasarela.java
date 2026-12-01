package pe.upn.demospring.pago;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Mercado Pago Checkout API (API de Pagos): POST https://api.mercadopago.com/v1/payments.
 *
 * - El Access Token (MP_ACCESS_TOKEN) se lee del .env y NUNCA sale del backend.
 * - payment_method_id = "yape", installments = 1 (Yape funciona como una tarjeta de debito).
 * - X-Idempotency-Key evita cobros duplicados si la misma peticion se reenvia.
 * Se usa RestClient de Spring con Map: no hace falta agregar el SDK de Mercado Pago al pom.
 */
@Component
public class MercadoPagoPasarela implements PasarelaPagos {
    private static final Logger log = LoggerFactory.getLogger(MercadoPagoPasarela.class);
    private static final String URL_API = "https://api.mercadopago.com";

    private final String accessToken;
    private final RestClient cliente;

    public MercadoPagoPasarela(@Value("${MP_ACCESS_TOKEN:}") String accessToken) {
        this.accessToken = accessToken == null ? "" : accessToken.trim();
        this.cliente = RestClient.builder().baseUrl(URL_API).build();
    }

    @Override
    public ResultadoPago cobrarYape(String tokenYape, double monto, String emailPagador, String descripcion,
            String referencia, String idempotencia) {
        if (accessToken.isEmpty()) {
            throw new IllegalStateException("Los pagos con Yape no estan configurados (falta MP_ACCESS_TOKEN en el .env)");
        }

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("token", tokenYape);
        cuerpo.put("transaction_amount", monto);
        cuerpo.put("installments", 1);
        cuerpo.put("payment_method_id", "yape");
        cuerpo.put("description", descripcion);
        cuerpo.put("external_reference", referencia);
        cuerpo.put("payer", Map.of("email", emailPagador));

        try {
            Map<String, Object> respuesta = cliente.post()
                    .uri("/v1/payments")
                    .header("Authorization", "Bearer " + accessToken)
                    .header("X-Idempotency-Key", idempotencia)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(cuerpo)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {
                    });
            if (respuesta == null) {
                throw new IllegalStateException("Mercado Pago no devolvio una respuesta");
            }
            return new ResultadoPago(texto(respuesta.get("status")), texto(respuesta.get("status_detail")),
                    texto(respuesta.get("id")));
        } catch (RestClientResponseException ex) {
            int codigo = ex.getStatusCode().value();
            log.warn("Mercado Pago respondio {} al cobrar la referencia {}: {}", codigo, referencia,
                    ex.getResponseBodyAsString());
            if (codigo == 401 || codigo == 403) {
                throw new IllegalStateException("Mercado Pago rechazo las credenciales: revisa MP_ACCESS_TOKEN en el .env");
            }
            // 400: token vencido o ya usado, datos invalidos, etc. Se trata como un rechazo.
            return new ResultadoPago("rejected", "solicitud_invalida", null);
        } catch (ResourceAccessException ex) {
            throw new IllegalStateException("No se pudo conectar con Mercado Pago. Intenta nuevamente en unos segundos");
        }
    }

    private static String texto(Object valor) {
        return valor == null ? null : String.valueOf(valor);
    }
}
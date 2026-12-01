package pe.upn.demospring.pago;

/**
 * Cobro con una pasarela externa. La implementacion real es MercadoPagoPasarela;
 * en las pruebas automatizadas se reemplaza por una falsa (no se llama a Internet).
 */
public interface PasarelaPagos {

    /**
     * Cobra con Yape.
     * @param tokenYape      token de un solo uso generado en el navegador (celular + OTP)
     * @param monto          monto en soles, calculado por el backend
     * @param emailPagador   correo del cliente
     * @param descripcion    texto que vera el cliente en su comprobante
     * @param referencia     nuestra referencia (id de la reserva)
     * @param idempotencia   clave unica del intento: si la peticion se repite, Mercado Pago no cobra dos veces
     */
    ResultadoPago cobrarYape(String tokenYape, double monto, String emailPagador, String descripcion,
            String referencia, String idempotencia);
}
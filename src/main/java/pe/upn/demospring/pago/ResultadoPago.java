package pe.upn.demospring.pago;

/**
 * Lo que respondio la pasarela.
 * @param estado    approved, rejected o in_process
 * @param detalle   status_detail (ej. accredited, cc_rejected_call_for_authorize)
 * @param idExterno id del pago en Mercado Pago (puede ser null si la solicitud fue rechazada antes de crearse)
 */
public record ResultadoPago(String estado, String detalle, String idExterno) {

    public boolean aprobado() {
        return "approved".equals(estado);
    }
}
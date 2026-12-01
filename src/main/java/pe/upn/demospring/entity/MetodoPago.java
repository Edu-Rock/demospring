package pe.upn.demospring.entity;

/** Como se pago una reserva. Se guarda en reservas.metodo_pago y en pagos.metodo. */
public enum MetodoPago {
    /** Pago en linea con Yape (Mercado Pago, Checkout API). */
    YAPE,
    /** Cobro en el recinto, registrado por el administrador. */
    EFECTIVO
}
package pe.upn.demospring.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Cada intento de pago de una reserva (aprobado o rechazado). Sirve de historial y auditoria:
 * si un cliente reclama, se puede buscar el pago en Mercado Pago con "idExterno".
 */
@Entity
@Table(name = "pagos", indexes = @Index(name = "idx_pagos_reserva", columnList = "id_reserva"))
public class Pago {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_reserva", nullable = false, foreignKey = @ForeignKey(name = "fk_pagos_reserva"))
    private Reserva reserva;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodo", nullable = false, length = 20)
    private MetodoPago metodo;

    @Column(name = "monto", nullable = false)
    private Double monto;

    /** approved / rejected / in_process (texto de Mercado Pago) o "approved" para efectivo. */
    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    /** status_detail de Mercado Pago (ej. accredited, cc_rejected_call_for_authorize). */
    @Column(name = "detalle", length = 80)
    private String detalle;

    /** Id del pago en Mercado Pago (null en efectivo). */
    @Column(name = "id_externo", length = 40)
    private String idExterno;

    @Column(name = "fecha_pago", nullable = false)
    private LocalDateTime fecha;

    protected Pago() {
    }

    public Pago(Reserva reserva, MetodoPago metodo, Double monto, String estado, String detalle, String idExterno,
            LocalDateTime fecha) {
        this.reserva = reserva;
        this.metodo = metodo;
        this.monto = monto;
        this.estado = estado;
        this.detalle = detalle;
        this.idExterno = idExterno;
        this.fecha = fecha;
    }

    public boolean aprobado() {
        return "approved".equals(estado);
    }

    public Long getId() {
        return id;
    }

    public Reserva getReserva() {
        return reserva;
    }

    public MetodoPago getMetodo() {
        return metodo;
    }

    public Double getMonto() {
        return monto;
    }

    public String getEstado() {
        return estado;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getIdExterno() {
        return idExterno;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
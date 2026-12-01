package pe.upn.demospring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Jugador escrito en una solicitud de inscripcion (se copia al equipo cuando se aprueba). */
@Embeddable
public class JugadorSolicitado {
    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "numero_camiseta")
    private Integer numeroCamiseta;

    protected JugadorSolicitado() {
    }

    public JugadorSolicitado(String nombre, Integer numeroCamiseta) {
        this.nombre = nombre;
        this.numeroCamiseta = numeroCamiseta;
    }

    public String getNombre() {
        return nombre;
    }

    public Integer getNumeroCamiseta() {
        return numeroCamiseta;
    }
}
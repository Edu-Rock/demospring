package pe.upn.demospring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Goles de un jugador en un partido (cantidad >= 1). Sirve para la tabla de goleadores. */
@Entity
@Table(name = "goles")
public class Gol {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_gol")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_partido", nullable = false)
    private Partido partido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_jugador", nullable = false)
    private Jugador jugador;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    protected Gol() {
    }

    public Gol(Partido partido, Jugador jugador, int cantidad) {
        this.partido = partido;
        this.jugador = jugador;
        this.cantidad = cantidad;
    }

    public Long getId() {
        return id;
    }

    public Partido getPartido() {
        return partido;
    }

    public Jugador getJugador() {
        return jugador;
    }

    public Integer getCantidad() {
        return cantidad;
    }
}

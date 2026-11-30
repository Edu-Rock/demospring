package pe.upn.demospring.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Equipo inscrito en un campeonato. El grupo (A, B, C, D) se asigna al generar el fixture. */
@Entity
@Table(name = "equipos")
public class Equipo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_equipo")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_campeonato", nullable = false)
    private Campeonato campeonato;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "delegado", length = 100)
    private String delegado;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "grupo", length = 1)
    private String grupo;

    @OneToMany(mappedBy = "equipo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numeroCamiseta ASC, nombre ASC")
    private List<Jugador> jugadores = new ArrayList<>();

    protected Equipo() {
    }

    public Equipo(Campeonato campeonato, String nombre, String delegado, String telefono) {
        this.campeonato = campeonato;
        this.nombre = nombre;
        this.delegado = delegado;
        this.telefono = telefono;
    }

    public void actualizarDatos(String nombre, String delegado, String telefono) {
        this.nombre = nombre;
        this.delegado = delegado;
        this.telefono = telefono;
    }

    public void agregarJugador(String nombre, Integer numeroCamiseta) {
        jugadores.add(new Jugador(this, nombre, numeroCamiseta));
    }

    public void asignarGrupo(String grupo) {
        this.grupo = grupo;
    }

    public Long getId() {
        return id;
    }

    public Campeonato getCampeonato() {
        return campeonato;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDelegado() {
        return delegado;
    }

    public String getTelefono() {
        return telefono;
    }

    public String getGrupo() {
        return grupo;
    }

    public List<Jugador> getJugadores() {
        return jugadores;
    }
}

package pe.upn.demospring.entity;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import pe.upn.demospring.torneo.Fase;

/**
 * Partido de un campeonato.
 * - Fase GRUPOS: tiene grupo y jornada.
 * - Fases eliminatorias: tienen llave (1, 2, 3...). El ganador de la llave 1 juega contra el de la 2, etc.
 */
@Entity
@Table(name = "partidos")
public class Partido {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_partido")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_campeonato", nullable = false)
    private Campeonato campeonato;

    @Enumerated(EnumType.STRING)
    @Column(name = "fase", nullable = false, length = 20)
    private Fase fase;

    @Column(name = "grupo", length = 1)
    private String grupo;

    @Column(name = "jornada")
    private Integer jornada;

    @Column(name = "llave")
    private Integer llave;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_equipo_local", nullable = false)
    private Equipo equipoLocal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_equipo_visitante", nullable = false)
    private Equipo equipoVisitante;

    @Column(name = "goles_local")
    private Integer golesLocal;

    @Column(name = "goles_visitante")
    private Integer golesVisitante;

    @Column(name = "penales_local")
    private Integer penalesLocal;

    @Column(name = "penales_visitante")
    private Integer penalesVisitante;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPartido estado = EstadoPartido.PENDIENTE;

    @OneToMany(mappedBy = "partido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Gol> goles = new ArrayList<>();

    /** Cancha y horario del partido (mejora 4): una reserva de origen TORNEO. null = sin programar. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reserva")
    private Reserva reserva;

    protected Partido() {
    }

    private Partido(Campeonato campeonato, Fase fase, Equipo local, Equipo visitante) {
        this.campeonato = campeonato;
        this.fase = fase;
        this.equipoLocal = local;
        this.equipoVisitante = visitante;
    }

    public static Partido deGrupo(Campeonato campeonato, String grupo, int jornada, Equipo local, Equipo visitante) {
        Partido p = new Partido(campeonato, Fase.GRUPOS, local, visitante);
        p.grupo = grupo;
        p.jornada = jornada;
        return p;
    }

    public static Partido deEliminatoria(Campeonato campeonato, Fase fase, int llave, Equipo local, Equipo visitante) {
        Partido p = new Partido(campeonato, fase, local, visitante);
        p.llave = llave;
        return p;
    }

    public void registrarResultado(int golesLocal, int golesVisitante, Integer penalesLocal, Integer penalesVisitante) {
        this.golesLocal = golesLocal;
        this.golesVisitante = golesVisitante;
        this.penalesLocal = penalesLocal;
        this.penalesVisitante = penalesVisitante;
        this.estado = EstadoPartido.JUGADO;
    }

    public void reemplazarGoles(List<Gol> nuevos) {
        goles.clear();
        goles.addAll(nuevos);
    }

    public boolean jugado() {
        return estado == EstadoPartido.JUGADO;
    }

    /** Ganador del partido (por goles y, si hubo empate en eliminatoria, por penales). Null si empató o no se jugó. */
    public Equipo ganador() {
        if (!jugado()) {
            return null;
        }
        if (golesLocal > golesVisitante) {
            return equipoLocal;
        }
        if (golesVisitante > golesLocal) {
            return equipoVisitante;
        }
        if (penalesLocal != null && penalesVisitante != null && !penalesLocal.equals(penalesVisitante)) {
            return penalesLocal > penalesVisitante ? equipoLocal : equipoVisitante;
        }
        return null;
    }

    public Long getId() {
        return id;
    }

    public Campeonato getCampeonato() {
        return campeonato;
    }

    public Fase getFase() {
        return fase;
    }

    public String getGrupo() {
        return grupo;
    }

    public Integer getJornada() {
        return jornada;
    }

    public Integer getLlave() {
        return llave;
    }

    public Equipo getEquipoLocal() {
        return equipoLocal;
    }

    public Equipo getEquipoVisitante() {
        return equipoVisitante;
    }

    public Integer getGolesLocal() {
        return golesLocal;
    }

    public Integer getGolesVisitante() {
        return golesVisitante;
    }

    public Integer getPenalesLocal() {
        return penalesLocal;
    }

    public Integer getPenalesVisitante() {
        return penalesVisitante;
    }

    public EstadoPartido getEstado() {
        return estado;
    }

    public List<Gol> getGoles() {
        return goles;
    }

    public Reserva getReserva() {
        return reserva;
    }

    /** Enlaza el partido con el bloque reservado en la cancha (o null para quitarlo). */
    public void programar(Reserva reserva) {
        this.reserva = reserva;
    }
}

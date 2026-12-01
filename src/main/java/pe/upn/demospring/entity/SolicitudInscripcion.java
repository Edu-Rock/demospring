package pe.upn.demospring.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

/**
 * Inscripcion en linea de un equipo hecha por un cliente con su cuenta de Google.
 * - Modo APROBACION: queda PENDIENTE hasta que el administrador la aprueba (se crea el equipo) o la rechaza.
 * - Modo DIRECTA: se aprueba en el mismo momento.
 * El equipo real (tabla equipos) solo se crea al aprobarse: la logica del torneo no cambia.
 */
@Entity
@Table(name = "solicitudes_inscripcion", indexes = {
        @Index(name = "idx_solicitudes_campeonato", columnList = "id_campeonato, estado"),
        @Index(name = "idx_solicitudes_usuario", columnList = "id_usuario") })
public class SolicitudInscripcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_solicitud")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_campeonato", nullable = false, foreignKey = @ForeignKey(name = "fk_solicitudes_campeonato"))
    private Campeonato campeonato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false, foreignKey = @ForeignKey(name = "fk_solicitudes_usuario"))
    private Usuario usuario;

    @Column(name = "nombre_equipo", nullable = false, length = 100)
    private String nombreEquipo;

    @Column(name = "delegado", length = 100)
    private String delegado;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @ElementCollection
    @CollectionTable(name = "solicitud_jugadores", joinColumns = @JoinColumn(name = "id_solicitud"),
            foreignKey = @ForeignKey(name = "fk_solicitud_jugadores_solicitud"))
    @OrderColumn(name = "orden")
    private List<JugadorSolicitado> jugadores = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitud estado;

    @Column(name = "motivo_rechazo", length = 200)
    private String motivoRechazo;

    /** Equipo creado al aprobarse. */
    @Column(name = "id_equipo")
    private Long idEquipo;

    @Column(name = "fecha_solicitud", nullable = false)
    private LocalDateTime fechaSolicitud;

    @Column(name = "fecha_respuesta")
    private LocalDateTime fechaRespuesta;

    protected SolicitudInscripcion() {
    }

    public SolicitudInscripcion(Campeonato campeonato, Usuario usuario, String nombreEquipo, String delegado,
            String telefono, List<JugadorSolicitado> jugadores, LocalDateTime ahora) {
        this.campeonato = campeonato;
        this.usuario = usuario;
        this.nombreEquipo = nombreEquipo;
        this.delegado = delegado;
        this.telefono = telefono;
        this.jugadores = new ArrayList<>(jugadores);
        this.estado = EstadoSolicitud.PENDIENTE;
        this.fechaSolicitud = ahora;
    }

    public void aprobar(Long idEquipo, LocalDateTime ahora) {
        this.estado = EstadoSolicitud.APROBADA;
        this.idEquipo = idEquipo;
        this.motivoRechazo = null;
        this.fechaRespuesta = ahora;
    }

    public void rechazar(String motivo, LocalDateTime ahora) {
        this.estado = EstadoSolicitud.RECHAZADA;
        this.motivoRechazo = motivo;
        this.fechaRespuesta = ahora;
    }

    public void retirar(LocalDateTime ahora) {
        this.estado = EstadoSolicitud.RETIRADA;
        this.fechaRespuesta = ahora;
    }

    public Long getId() {
        return id;
    }

    public Campeonato getCampeonato() {
        return campeonato;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public String getNombreEquipo() {
        return nombreEquipo;
    }

    public String getDelegado() {
        return delegado;
    }

    public String getTelefono() {
        return telefono;
    }

    public List<JugadorSolicitado> getJugadores() {
        return jugadores;
    }

    public EstadoSolicitud getEstado() {
        return estado;
    }

    public String getMotivoRechazo() {
        return motivoRechazo;
    }

    public Long getIdEquipo() {
        return idEquipo;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    public LocalDateTime getFechaRespuesta() {
        return fechaRespuesta;
    }
}
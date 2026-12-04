package pe.upn.demospring.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Index;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "reservas", indexes = @Index(name = "idx_reservas_cancha_fecha", columnList = "id_cancha, fecha_reserva"))
public class Reserva {
    public static final String ORIGEN_TORNEO = "TORNEO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cancha", nullable = false, foreignKey = @ForeignKey(name = "fk_reservas_cancha"))
    private Cancha cancha;

    @Column(name = "cliente_nombre", nullable = false, length = 100)
    private String clienteNombre;

    @Column(name = "cliente_telefono", length = 20)
    private String clienteTelefono;

    @Column(name = "fecha_reserva", nullable = false)
    private LocalDate fechaReserva;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "total_pago", nullable = false)
    private Double totalPago;

    @Column(name = "estado_reserva", length = 30)
    private String estadoReserva;

    /**
     * Cliente que hizo la reserva en linea con su cuenta de Google.
     * Es null en las reservas que registra el administrador (por telefono o en el recinto).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", foreignKey = @ForeignKey(name = "fk_reservas_usuario"))
    private Usuario usuario;

    /** Como se pago (YAPE o EFECTIVO). null = todavia no se registra el pago. */
    @Enumerated(EnumType.STRING)
    @Column(name = "metodo_pago", length = 20)
    private MetodoPago metodoPago;

    /** Codigo para el check-in en el recinto (ej. CG-7KX9M2). Se genera al crear la reserva. */
    @Column(name = "codigo", length = 12, unique = true)
    private String codigo;

    /** Cuando el administrador registro que el cliente llego (check-in). null = todavia no llega. */
    @Column(name = "fecha_asistencia")
    private LocalDateTime fechaAsistencia;

    /** null = reserva normal; "TORNEO" = horario tomado por un partido de un campeonato (mejora 4). */
    @Column(name = "origen", length = 20)
    private String origen;

    protected Reserva() {
    }

    public Reserva(
            Cancha cancha,
            String clienteNombre,
            String clienteTelefono,
            LocalDate fechaReserva,
            LocalTime horaInicio,
            LocalTime horaFin,
            Double totalPago,
            String estadoReserva) {
        this.cancha = cancha;
        this.clienteNombre = clienteNombre;
        this.clienteTelefono = clienteTelefono;
        this.fechaReserva = fechaReserva;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.totalPago = totalPago;
        this.estadoReserva = estadoReserva;
        this.codigo = CodigoReserva.generar();
    }

    public void actualizarDatos(
            Cancha cancha,
            String clienteNombre,
            String clienteTelefono,
            LocalDate fechaReserva,
            LocalTime horaInicio,
            LocalTime horaFin,
            Double totalPago,
            String estadoReserva) {
        this.cancha = cancha;
        this.clienteNombre = clienteNombre;
        this.clienteTelefono = clienteTelefono;
        this.fechaReserva = fechaReserva;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.totalPago = totalPago;
        this.estadoReserva = estadoReserva;
    }

    /** Cambio parcial (PATCH): solo el estado. */
    public void cambiarEstado(String estadoReserva) {
        this.estadoReserva = estadoReserva;
    }

    /** Pago aprobado: guarda el metodo y la reserva queda CONFIRMADA. */
    public void registrarPago(MetodoPago metodo) {
        this.metodoPago = metodo;
        this.estadoReserva = EstadoReserva.CONFIRMADA.name();
    }

    /** Check-in: el cliente llego al recinto. */
    public void registrarAsistencia(LocalDateTime momento) {
        this.fechaAsistencia = momento;
    }

    /** Partido de torneo: no se cobra por hora (el torneo cobra la inscripcion). */
    public void marcarComoTorneo() {
        this.origen = ORIGEN_TORNEO;
        this.totalPago = 0.0;
    }

    public boolean esDeTorneo() {
        return ORIGEN_TORNEO.equals(origen);
    }

    /** Para reservas creadas antes de que existiera el codigo. */
    public void asignarCodigo(String codigo) {
        this.codigo = codigo;
    }

    /** Vincula la reserva con el cliente que la hizo en linea. */
    public void asignarUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Long getId() {
        return id;
    }

    public Cancha getCancha() {
        return cancha;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public LocalDate getFechaReserva() {
        return fechaReserva;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public Double getTotalPago() {
        return totalPago;
    }

    public String getEstadoReserva() {
        return estadoReserva;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public MetodoPago getMetodoPago() {
        return metodoPago;
    }

    public String getCodigo() {
        return codigo;
    }

    public LocalDateTime getFechaAsistencia() {
        return fechaAsistencia;
    }

    public String getOrigen() {
        return origen;
    }
}

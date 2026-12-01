package pe.upn.demospring.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "campeonatos")
public class Campeonato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_campeonato")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(name = "premio")
    private Double premio;

    @Column(name = "estado", length = 30)
    private String estado;

    /** Nombre del equipo campeón (se llena al registrar el resultado de la final). */
    @Column(name = "campeon", length = 100)
    private String campeon;

    /** Inscripcion en linea: APROBACION (por defecto) o DIRECTA. null en campeonatos antiguos = APROBACION. */
    @Enumerated(EnumType.STRING)
    @Column(name = "modo_inscripcion", length = 20)
    private ModoInscripcion modoInscripcion;

    protected Campeonato() {
    }

    public Campeonato(String nombre, LocalDate fechaInicio, LocalDate fechaFin, Double premio, String estado) {
        this.nombre = nombre;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.premio = premio;
        this.estado = estado;
    }

    public void actualizarDatos(String nombre, LocalDate fechaInicio, LocalDate fechaFin, Double premio, String estado) {
        this.nombre = nombre;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.premio = premio;
        this.estado = estado;
    }

    public void cambiarModoInscripcion(ModoInscripcion modo) {
        this.modoInscripcion = modo;
    }

    public ModoInscripcion getModoInscripcion() {
        return modoInscripcion == null ? ModoInscripcion.APROBACION : modoInscripcion;
    }

    public void cambiarEstado(String estado) {
        this.estado = estado;
    }

    public void declararCampeon(String campeon) {
        this.campeon = campeon;
        this.estado = EstadoCampeonato.FINALIZADO.name();
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public Double getPremio() {
        return premio;
    }

    public String getEstado() {
        return estado;
    }

    public String getCampeon() {
        return campeon;
    }
}
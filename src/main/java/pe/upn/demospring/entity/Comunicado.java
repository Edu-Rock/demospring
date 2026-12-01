package pe.upn.demospring.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

/**
 * Comunicado del recinto que se muestra en la pagina de inicio.
 * Lo escribe el administrador o lo publica el sistema solo (automatico = true) cuando pasa algo:
 * se abre un campeonato, arranca el fixture, empiezan las eliminatorias, hay campeon o una cancha cambia de estado.
 */
@Entity
@Table(name = "comunicados", indexes = @Index(name = "idx_comunicados_referencia", columnList = "referencia"))
public class Comunicado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_comunicado")
    private Long id;

    @Column(name = "titulo", nullable = false, length = 120)
    private String titulo;

    @Column(name = "contenido", nullable = false, length = 1000)
    private String contenido;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoComunicado tipo;

    /** Los fijados aparecen primero. */
    @Column(name = "fijado", nullable = false)
    private boolean fijado;

    /** true = lo publico el sistema (aviso automatico). */
    @Column(name = "automatico", nullable = false)
    private boolean automatico;

    @Column(name = "fecha_publicacion", nullable = false)
    private LocalDateTime fechaPublicacion;

    /** Ultimo dia en que se muestra. null = no vence. */
    @Column(name = "vence_el")
    private LocalDate venceEl;

    /** Ruta del frontend para "Ver mas" (ej. /campeonatos/5). */
    @Column(name = "enlace", length = 200)
    private String enlace;

    /**
     * Tema del aviso automatico (ej. "campeonato:5", "cancha:3"). Un aviso nuevo del mismo tema
     * reemplaza (vence) a los anteriores, para no llenar la portada de avisos viejos.
     */
    @Column(name = "referencia", length = 40)
    private String referencia;

    protected Comunicado() {
    }

    public Comunicado(String titulo, String contenido, TipoComunicado tipo, boolean fijado, LocalDate venceEl,
            String enlace, boolean automatico, String referencia, LocalDateTime ahora) {
        this.titulo = titulo;
        this.contenido = contenido;
        this.tipo = tipo;
        this.fijado = fijado;
        this.venceEl = venceEl;
        this.enlace = enlace;
        this.automatico = automatico;
        this.referencia = referencia;
        this.fechaPublicacion = ahora;
    }

    public void actualizar(String titulo, String contenido, TipoComunicado tipo, boolean fijado, LocalDate venceEl,
            String enlace) {
        this.titulo = titulo;
        this.contenido = contenido;
        this.tipo = tipo;
        this.fijado = fijado;
        this.venceEl = venceEl;
        this.enlace = enlace;
    }

    public void fijar(boolean fijado) {
        this.fijado = fijado;
    }

    /** Deja de mostrarse desde hoy (vence ayer). */
    public void vencer(LocalDate hoy) {
        this.venceEl = hoy.minusDays(1);
    }

    public boolean vigente(LocalDate hoy) {
        return venceEl == null || !venceEl.isBefore(hoy);
    }

    public Long getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getContenido() {
        return contenido;
    }

    public TipoComunicado getTipo() {
        return tipo;
    }

    public boolean isFijado() {
        return fijado;
    }

    public boolean isAutomatico() {
        return automatico;
    }

    public LocalDateTime getFechaPublicacion() {
        return fechaPublicacion;
    }

    public LocalDate getVenceEl() {
        return venceEl;
    }

    public String getEnlace() {
        return enlace;
    }

    public String getReferencia() {
        return referencia;
    }
}
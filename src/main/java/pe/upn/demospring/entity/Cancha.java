package pe.upn.demospring.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "canchas")
public class Cancha {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cancha")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "tipo_grass", nullable = false, length = 50)
    private String tipoGrass;

    @Column(name = "precio_hora", nullable = false)
    private Double precioHora;

    @Column(name = "estado", length = 30)
    private String estado;

    // ---- Detalles opcionales para las tarjetas de disponibilidad (fase 3) ----
    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    @Column(name = "modalidad", length = 20)
    private String modalidad;

    @Column(name = "capacidad_jugadores")
    private Integer capacidadJugadores;

    /** Precio por hora en hora punta (desde las 18:00 y fines de semana). null = siempre el precio normal. */
    @Column(name = "precio_hora_punta")
    private Double precioHoraPunta;

    /** Servicios separados por coma, ej. "BANOS,ILUMINACION" (ServicioCancha). null = ninguno. */
    @Column(name = "servicios", length = 200)
    private String servicios;

    protected Cancha() {
    }

    public Cancha(String nombre, String tipoGrass, Double precioHora, String estado) {
        this.nombre = nombre;
        this.tipoGrass = tipoGrass;
        this.precioHora = precioHora;
        this.estado = estado;
    }

    public void actualizarDatos(String nombre, String tipoGrass, Double precioHora, String estado) {
        this.nombre = nombre;
        this.tipoGrass = tipoGrass;
        this.precioHora = precioHora;
        this.estado = estado;
    }

    /** Foto, modalidad y capacidad (todos opcionales). */
    public void actualizarDetalles(String imagenUrl, String modalidad, Integer capacidadJugadores) {
        this.imagenUrl = imagenUrl;
        this.modalidad = modalidad;
        this.capacidadJugadores = capacidadJugadores;
    }

    public void actualizarPrecioPunta(Double precioHoraPunta) {
        this.precioHoraPunta = precioHoraPunta;
    }

    /** Recibe el texto ya validado por ServicioCancha.aColumna(...). */
    public void actualizarServicios(String servicios) {
        this.servicios = servicios;
    }

    public String getServicios() {
        return servicios;
    }

    public Double getPrecioHoraPunta() {
        return precioHoraPunta;
    }

    public String getImagenUrl() {
        return imagenUrl;
    }

    public String getModalidad() {
        return modalidad;
    }

    public Integer getCapacidadJugadores() {
        return capacidadJugadores;
    }

    /** Cambio parcial (PATCH): solo el estado. */
    public void cambiarEstado(String estado) {
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getTipoGrass() {
        return tipoGrass;
    }

    public Double getPrecioHora() {
        return precioHora;
    }

    public String getEstado() {
        return estado;
    }
}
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

package pe.upn.demospring.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Persona que inicio sesion con Google. Se crea automaticamente en su primer ingreso.
 * No se guarda ninguna contrasena: Google es quien verifica la identidad.
 */
@Entity
@Table(name = "usuarios", uniqueConstraints = @UniqueConstraint(name = "uq_usuarios_email", columnNames = "email"))
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    /** Siempre en minusculas para que "Ana@Gmail.com" y "ana@gmail.com" sean la misma cuenta. */
    @Column(name = "email", nullable = false, length = 150)
    private String email;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private Rol rol;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDateTime fechaRegistro;

    @Column(name = "ultimo_acceso")
    private LocalDateTime ultimoAcceso;

    protected Usuario() {
    }

    public Usuario(String email, String nombre, String fotoUrl, Rol rol, LocalDateTime ahora) {
        this.email = email;
        this.nombre = nombre;
        this.fotoUrl = fotoUrl;
        this.rol = rol;
        this.fechaRegistro = ahora;
        this.ultimoAcceso = ahora;
    }

    /** En cada ingreso se refrescan nombre y foto (pudieron cambiar en Google) y el rol. */
    public void registrarAcceso(String nombre, String fotoUrl, Rol rol, LocalDateTime ahora) {
        this.nombre = nombre;
        this.fotoUrl = fotoUrl;
        this.rol = rol;
        this.ultimoAcceso = ahora;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getNombre() {
        return nombre;
    }

    public String getFotoUrl() {
        return fotoUrl;
    }

    public Rol getRol() {
        return rol;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public LocalDateTime getUltimoAcceso() {
        return ultimoAcceso;
    }
}
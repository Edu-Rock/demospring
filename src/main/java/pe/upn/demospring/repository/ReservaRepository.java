package pe.upn.demospring.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import pe.upn.demospring.entity.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    /** Carga la cancha junto con las reservas para evitar N+1 al armar la respuesta. */
    @Override
    @EntityGraph(attributePaths = "cancha")
    Page<Reserva> findAll(Pageable pageable);

    boolean existsByCanchaId(Long idCancha);

    @Query("SELECT r FROM Reserva r WHERE r.cancha.id = :idCancha " +
           "AND r.fechaReserva = :fecha " +
           "AND r.estadoReserva <> 'CANCELADA' " +
           "AND (:horaInicio < r.horaFin AND :horaFin > r.horaInicio)")
    List<Reserva> verificarCruceHorario(
            @Param("idCancha") Long idCancha,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin);

    /** Igual que la anterior, ignorando la propia reserva (para actualizaciones). */
    @Query("SELECT r FROM Reserva r WHERE r.cancha.id = :idCancha " +
           "AND r.id <> :idReserva " +
           "AND r.fechaReserva = :fecha " +
           "AND r.estadoReserva <> 'CANCELADA' " +
           "AND (:horaInicio < r.horaFin AND :horaFin > r.horaInicio)")
    List<Reserva> verificarCruceHorarioExcluyendo(
            @Param("idCancha") Long idCancha,
            @Param("idReserva") Long idReserva,
            @Param("fecha") LocalDate fecha,
            @Param("horaInicio") LocalTime horaInicio,
            @Param("horaFin") LocalTime horaFin);

    /** Reservas activas (no canceladas) de una cancha desde ahora en adelante. */
    @Query("SELECT COUNT(r) FROM Reserva r WHERE r.cancha.id = :idCancha " +
           "AND r.estadoReserva <> 'CANCELADA' " +
           "AND (r.fechaReserva > :hoy OR (r.fechaReserva = :hoy AND r.horaInicio >= :ahora))")
    long contarActivasFuturas(
            @Param("idCancha") Long idCancha,
            @Param("hoy") LocalDate hoy,
            @Param("ahora") LocalTime ahora);

    /** Todas las reservas (incluidas canceladas) entre dos fechas, con su cancha. Para reportes. */
    @Query("SELECT r FROM Reserva r JOIN FETCH r.cancha WHERE r.fechaReserva BETWEEN :desde AND :hasta " +
           "ORDER BY r.fechaReserva ASC, r.horaInicio ASC")
    List<Reserva> buscarPorRango(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    /** Reservas activas de todas las canchas en una fecha (para el resumen del día, una sola consulta). */
    @Query("SELECT r FROM Reserva r JOIN FETCH r.cancha WHERE r.fechaReserva = :fecha " +
           "AND r.estadoReserva <> 'CANCELADA' ORDER BY r.horaInicio ASC")
    List<Reserva> buscarActivasPorFecha(@Param("fecha") LocalDate fecha);

    /** Reservas activas (no canceladas) de una cancha en una fecha, ordenadas por hora. */
    @Query("SELECT r FROM Reserva r WHERE r.cancha.id = :idCancha " +
           "AND r.fechaReserva = :fecha " +
           "AND r.estadoReserva <> 'CANCELADA' " +
           "ORDER BY r.horaInicio ASC")
    List<Reserva> buscarActivasPorCanchaYFecha(
            @Param("idCancha") Long idCancha,
            @Param("fecha") LocalDate fecha);

    /** Reservas de un cliente (Mis reservas), las mas recientes primero, con su cancha. */
    @Query("SELECT r FROM Reserva r JOIN FETCH r.cancha WHERE r.usuario.id = :idUsuario " +
           "ORDER BY r.fechaReserva DESC, r.horaInicio DESC")
    List<Reserva> buscarPorUsuario(@Param("idUsuario") Long idUsuario);

    /** Bloquea la reserva mientras se cobra: dos clics seguidos en "Pagar" no generan dos cobros. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reserva r WHERE r.id = :id")
    Optional<Reserva> buscarPorIdConBloqueo(@Param("id") Long id);

    /** Check-in: busca la reserva por su codigo (CG-7KX9M2), con su cancha. */
    @Query("SELECT r FROM Reserva r JOIN FETCH r.cancha WHERE r.codigo = :codigo")
    Optional<Reserva> buscarPorCodigo(@Param("codigo") String codigo);

    /** Reservas desde una fecha que todavia no tienen codigo (creadas antes de esta version). */
    @Query("SELECT r FROM Reserva r WHERE r.codigo IS NULL AND r.fechaReserva >= :desde")
    List<Reserva> buscarSinCodigoDesde(@Param("desde") LocalDate desde);

    /** Reservas CONFIRMADAS con codigo entre dos fechas (reporte de inasistencias), con su cancha. */
    @Query("SELECT r FROM Reserva r JOIN FETCH r.cancha WHERE r.fechaReserva BETWEEN :desde AND :hasta " +
           "AND r.estadoReserva = 'CONFIRMADA' AND r.codigo IS NOT NULL " +
           "AND (r.origen IS NULL OR r.origen <> 'TORNEO') " +
           "ORDER BY r.fechaReserva ASC, r.horaInicio ASC")
    List<Reserva> buscarConfirmadasConCodigo(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);
}

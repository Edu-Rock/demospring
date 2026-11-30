package pe.upn.demospring.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import pe.upn.demospring.entity.Cancha;

public interface CanchaRepository extends JpaRepository<Cancha, Long> {
    @Query("SELECT c FROM Cancha c WHERE c.estado = :estado")
    List<Cancha> buscarPorEstado(@Param("estado") String estado);

    /**
     * Bloquea la fila de la cancha durante la transaccion para serializar las
     * reservas concurrentes sobre la misma cancha (evita condiciones de carrera).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cancha c WHERE c.id = :id")
    Optional<Cancha> buscarPorIdConBloqueo(@Param("id") Long id);
}

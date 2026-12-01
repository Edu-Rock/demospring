package pe.upn.demospring.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import pe.upn.demospring.entity.Comunicado;

public interface ComunicadoRepository extends JpaRepository<Comunicado, Long> {

    /** Los que se muestran hoy: fijados primero, luego los mas recientes. */
    @Query("SELECT c FROM Comunicado c WHERE c.venceEl IS NULL OR c.venceEl >= :hoy " +
           "ORDER BY c.fijado DESC, c.fechaPublicacion DESC, c.id DESC")
    List<Comunicado> buscarVigentes(@Param("hoy") LocalDate hoy, Pageable pageable);

    /** Todos (incluidos los vencidos) para el administrador, los mas recientes primero. */
    @Query("SELECT c FROM Comunicado c ORDER BY c.fechaPublicacion DESC, c.id DESC")
    Page<Comunicado> buscarTodos(Pageable pageable);

    /** Avisos automaticos de un mismo tema (para reemplazarlos por el nuevo). */
    List<Comunicado> findByReferenciaAndAutomaticoTrue(String referencia);
}
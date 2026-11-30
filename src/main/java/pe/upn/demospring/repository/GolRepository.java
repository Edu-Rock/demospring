package pe.upn.demospring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import pe.upn.demospring.entity.Gol;

public interface GolRepository extends JpaRepository<Gol, Long> {

    /** Fila de la tabla de goleadores (proyección de Spring Data). */
    interface GoleadorFila {
        Long getIdJugador();

        String getJugador();

        String getEquipo();

        Long getGoles();
    }

    @Query("""
            SELECT j.id AS idJugador, j.nombre AS jugador, e.nombre AS equipo, SUM(g.cantidad) AS goles
            FROM Gol g JOIN g.jugador j JOIN j.equipo e JOIN g.partido p
            WHERE p.campeonato.id = :idCampeonato
            GROUP BY j.id, j.nombre, e.nombre
            ORDER BY SUM(g.cantidad) DESC, j.nombre ASC
            """)
    List<GoleadorFila> goleadores(@Param("idCampeonato") Long idCampeonato);
}

package pe.upn.demospring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Partido;
import pe.upn.demospring.torneo.Fase;

public interface PartidoRepository extends JpaRepository<Partido, Long> {
    List<Partido> findByCampeonatoId(Long idCampeonato);

    List<Partido> findByCampeonatoIdAndFaseOrderByLlaveAsc(Long idCampeonato, Fase fase);

    boolean existsByCampeonatoId(Long idCampeonato);

    boolean existsByCampeonatoIdAndFase(Long idCampeonato, Fase fase);

    boolean existsByCampeonatoIdAndFaseNot(Long idCampeonato, Fase fase);
}

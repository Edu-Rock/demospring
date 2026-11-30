package pe.upn.demospring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Equipo;

public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    List<Equipo> findByCampeonatoIdOrderByNombreAsc(Long idCampeonato);

    long countByCampeonatoId(Long idCampeonato);

    boolean existsByCampeonatoIdAndNombreIgnoreCase(Long idCampeonato, String nombre);

    boolean existsByCampeonatoIdAndNombreIgnoreCaseAndIdNot(Long idCampeonato, String nombre, Long id);
}

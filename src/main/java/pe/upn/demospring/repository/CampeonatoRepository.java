package pe.upn.demospring.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Campeonato;

public interface CampeonatoRepository extends JpaRepository<Campeonato, Long> {
}

package pe.upn.demospring.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Jugador;

public interface JugadorRepository extends JpaRepository<Jugador, Long> {
}

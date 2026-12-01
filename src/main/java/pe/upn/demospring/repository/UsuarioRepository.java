package pe.upn.demospring.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);
}
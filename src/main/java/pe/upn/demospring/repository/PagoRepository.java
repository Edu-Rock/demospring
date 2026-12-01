package pe.upn.demospring.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Intentos de pago de una reserva, del mas reciente al mas antiguo. */
    List<Pago> findByReservaIdOrderByFechaDesc(Long idReserva);
}
package pe.upn.demospring.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Intentos de pago de una reserva, del mas reciente al mas antiguo. */
    List<Pago> findByReservaIdOrderByFechaDesc(Long idReserva);

    /** Ultimo pago de una reserva con el estado indicado ("approved" = pago aprobado, del que sale el comprobante). */
    Optional<Pago> findFirstByReservaIdAndEstadoOrderByFechaDesc(Long idReserva, String estado);
}
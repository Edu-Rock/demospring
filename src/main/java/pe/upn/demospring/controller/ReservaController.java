package pe.upn.demospring.controller;

import java.net.URI;
import java.time.LocalDate;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.dto.EstadoRequest;
import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.ComprobanteService;
import pe.upn.demospring.service.PagoService;
import pe.upn.demospring.service.ReservaService;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas")
public class ReservaController {
    private final ReservaService servicio;
    private final PagoService pagoService;
    private final ComprobanteService comprobanteService;

    public ReservaController(ReservaService servicio, PagoService pagoService,
            ComprobanteService comprobanteService) {
        this.servicio = servicio;
        this.pagoService = pagoService;
        this.comprobanteService = comprobanteService;
    }

    @GetMapping
    public PageResponse<ReservaResponse> obtenerReservas(@ParameterObject Pageable pageable) {
        return servicio.obtenerReservas(pageable);
    }

    /**
     * Publico: bloques ocupados y libres de una cancha en una fecha.
     * Ejemplo: GET /api/reservas/disponibilidad?idCancha=1&fecha=2026-12-05
     */
    @GetMapping("/disponibilidad")
    public DisponibilidadResponse consultarDisponibilidad(
            @RequestParam Long idCancha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.consultarDisponibilidad(idCancha, fecha);
    }

    @GetMapping("/{id}")
    public ReservaResponse obtenerReservaPorId(@PathVariable Long id) {
        return servicio.obtenerReservaPorId(id);
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> crearReserva(@Valid @RequestBody ReservaRequest solicitud) {
        ReservaResponse guardado = servicio.crearReserva(solicitud);
        return ResponseEntity
                .created(URI.create("/api/reservas/" + guardado.id()))
                .body(guardado);
    }

    @PutMapping("/{id}")
    public ReservaResponse actualizarReserva(@PathVariable Long id, @Valid @RequestBody ReservaRequest solicitud) {
        return servicio.actualizarReserva(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar solo el estado (PENDIENTE, CONFIRMADA, CANCELADA). Reactivar revisa cruces (409)")
    public ReservaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest solicitud) {
        return servicio.cambiarEstado(id, solicitud.estado());
    }

    @PostMapping("/{id}/pago-efectivo")
    @Operation(summary = "Registrar que el cliente pago en efectivo en el recinto: la reserva queda CONFIRMADA (409 si ya estaba pagada o cancelada)")
    public ReservaResponse registrarPagoEfectivo(@PathVariable Long id) {
        return pagoService.registrarEfectivo(id);
    }

    @GetMapping("/{id}/comprobante")
    @Operation(summary = "Comprobante de pago (recibo) de cualquier reserva pagada con Yape o en efectivo. 404 si aun no tiene pago")
    public ComprobanteResponse comprobante(@PathVariable Long id) {
        return comprobanteService.deReserva(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarReserva(@PathVariable Long id) {
        servicio.eliminarReserva(id);
        return ResponseEntity.noContent().build();
    }
}
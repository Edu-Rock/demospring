package pe.upn.demospring.controller;

import java.net.URI;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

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
import pe.upn.demospring.dto.EstadoRequest;
import pe.upn.demospring.dto.CambioEstadoCanchaResponse;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.DisponibilidadDiaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

@RestController
@RequestMapping("/api/canchas")
@Tag(name = "Canchas")
public class CanchaController {
    private final CanchaService servicio;
    private final ReservaService reservaService;

    public CanchaController(CanchaService servicio, ReservaService reservaService) {
        this.servicio = servicio;
        this.reservaService = reservaService;
    }

    /**
     * Público. Resumen del día de todas las canchas para las tarjetas de inicio.
     * Ejemplo: GET /api/canchas/disponibilidad?fecha=2026-12-05 (sin fecha = hoy en Lima).
     */
    @GetMapping("/disponibilidad")
    @Operation(summary = "Disponibilidad del día de todas las canchas (horas libres, reservadas y próximo horario)")
    public List<DisponibilidadDiaResponse> disponibilidadDelDia(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return reservaService.resumenDelDia(fecha != null ? fecha : LocalDate.now(ZoneId.of("America/Lima")));
    }

    @GetMapping
    public PageResponse<CanchaResponse> obtenerCanchas(@ParameterObject Pageable pageable) {
        return servicio.obtenerCanchas(pageable);
    }

    @GetMapping("/{id}")
    public CanchaResponse obtenerCanchaPorId(@PathVariable Long id) {
        return servicio.obtenerCanchaPorId(id);
    }

    @PostMapping
    public ResponseEntity<CanchaResponse> crearCancha(@Valid @RequestBody CanchaRequest solicitud) {
        CanchaResponse guardado = servicio.crearCancha(solicitud);
        return ResponseEntity
                .created(URI.create("/api/canchas/" + guardado.id()))
                .body(guardado);
    }

    @PutMapping("/{id}")
    public CanchaResponse actualizarCancha(@PathVariable Long id, @Valid @RequestBody CanchaRequest solicitud) {
        return servicio.actualizarCancha(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar solo el estado (DISPONIBLE, MANTENIMIENTO, INACTIVA)")
    public CambioEstadoCanchaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest solicitud) {
        return servicio.cambiarEstado(id, solicitud.estado());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCancha(@PathVariable Long id) {
        servicio.eliminarCancha(id);
        return ResponseEntity.noContent().build();
    }
}
package pe.upn.demospring.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import pe.upn.demospring.dto.InasistenciasResponse;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.service.AsistenciaService;

/**
 * Check-in en el recinto y reporte de inasistencias. Solo ADMIN
 * (no estan entre las rutas publicas de SecurityConfig: caen en anyRequest().hasRole("ADMIN")).
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Check-in y asistencia")
public class AsistenciaController {
    private final AsistenciaService servicio;

    public AsistenciaController(AsistenciaService servicio) {
        this.servicio = servicio;
    }

    /** Ejemplo: GET /api/check-in/CG-7KX9M2 (tambien acepta cg-7kx9m2 o 7KX9M2) */
    @GetMapping("/check-in/{codigo}")
    @Operation(summary = "Ver la reserva de un codigo antes de registrar la llegada (404 si no existe)")
    public ReservaResponse buscar(@PathVariable String codigo) {
        return servicio.buscarPorCodigo(codigo);
    }

    /** Ejemplo: POST /api/check-in/CG-7KX9M2 (sin cuerpo) */
    @PostMapping("/check-in/{codigo}")
    @Operation(summary = "Registrar que el cliente llego. 409 si esta pendiente de pago, cancelada, es de otro dia o ya tenia check-in")
    public ReservaResponse registrar(@PathVariable String codigo) {
        return servicio.registrarAsistencia(codigo);
    }

    /** Ejemplo: GET /api/reportes/inasistencias?desde=2026-11-01&hasta=2026-11-30 */
    @GetMapping("/reportes/inasistencias")
    @Operation(summary = "Reservas confirmadas ya terminadas sin check-in (inasistencias) del periodo")
    public InasistenciasResponse inasistencias(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return servicio.inasistencias(desde, hasta);
    }
}

package pe.upn.demospring.controller;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import pe.upn.demospring.dto.ReporteResponse;
import pe.upn.demospring.service.ReporteService;

/** Reportes de gestión. Requieren JWT (no están en las rutas públicas de SecurityConfig). */
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes")
public class ReporteController {
    private final ReporteService servicio;

    public ReporteController(ReporteService servicio) {
        this.servicio = servicio;
    }

    /** Ejemplo: GET /api/reportes/resumen?desde=2026-11-01&hasta=2026-11-30 */
    @GetMapping("/resumen")
    @Operation(summary = "Indicadores, ingresos por mes, ocupación por cancha, mapa de calor y clientes frecuentes")
    public ReporteResponse resumen(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return servicio.resumen(desde, hasta);
    }

    /** Descarga el detalle de reservas del período en CSV (separado por ";", se abre en Excel). */
    @GetMapping("/reservas.csv")
    @Operation(summary = "Exportar reservas del período a CSV")
    public ResponseEntity<byte[]> csv(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        String nombre = "reservas_" + desde + "_" + hasta + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(servicio.csv(desde, hasta).getBytes(StandardCharsets.UTF_8));
    }
}
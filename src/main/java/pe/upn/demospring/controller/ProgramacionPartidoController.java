package pe.upn.demospring.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.ProgramacionRequest;
import pe.upn.demospring.service.ProgramacionPartidoService;

/**
 * Cancha y horario de los partidos de un torneo (mejora 4). Solo ADMIN:
 * PUT y DELETE no estan entre las rutas publicas de SecurityConfig.
 */
@RestController
@RequestMapping("/api/partidos")
@Tag(name = "Campeonatos")
public class ProgramacionPartidoController {
    private final ProgramacionPartidoService servicio;

    public ProgramacionPartidoController(ProgramacionPartidoService servicio) {
        this.servicio = servicio;
    }

    /**
     * Ejemplo: PUT /api/partidos/15/programacion
     * { "idCancha": 2, "fecha": "2026-12-07", "horaInicio": "09:00", "horaFin": "10:00" }
     */
    @PutMapping("/{idPartido}/programacion")
    @Operation(summary = "Asignar cancha y horario al partido: el bloque queda ocupado por el torneo (409 si se cruza)")
    public PartidoResponse programar(@PathVariable Long idPartido, @Valid @RequestBody ProgramacionRequest solicitud) {
        return servicio.programar(idPartido, solicitud);
    }

    @DeleteMapping("/{idPartido}/programacion")
    @Operation(summary = "Quitar la cancha y el horario del partido: el bloque vuelve a quedar libre")
    public PartidoResponse quitar(@PathVariable Long idPartido) {
        return servicio.quitarProgramacion(idPartido);
    }
}

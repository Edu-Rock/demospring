package pe.upn.demospring.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.RechazoRequest;
import pe.upn.demospring.dto.SolicitudInscripcionResponse;
import pe.upn.demospring.service.InscripcionService;

/** Revision de solicitudes de inscripcion (solo ADMIN: no esta entre las rutas publicas de SecurityConfig). */
@RestController
@RequestMapping("/api/solicitudes-inscripcion")
@Tag(name = "Solicitudes de inscripcion (administrador)")
public class SolicitudInscripcionController {
    private final InscripcionService servicio;

    public SolicitudInscripcionController(InscripcionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Solicitudes de un campeonato. Filtro opcional: estado=PENDIENTE")
    public List<SolicitudInscripcionResponse> listar(@RequestParam Long idCampeonato,
            @RequestParam(required = false) String estado) {
        return servicio.solicitudesDe(idCampeonato, estado);
    }

    @PatchMapping("/{id}/aprobar")
    @Operation(summary = "Aprobar: crea el equipo en el campeonato (409 si ya no hay cupo o el nombre se repite)")
    public SolicitudInscripcionResponse aprobar(@PathVariable Long id) {
        return servicio.aprobar(id);
    }

    @PatchMapping("/{id}/rechazar")
    @Operation(summary = "Rechazar con un motivo opcional que vera el cliente")
    public SolicitudInscripcionResponse rechazar(@PathVariable Long id, @Valid @RequestBody RechazoRequest solicitud) {
        return servicio.rechazar(id, solicitud.motivo());
    }
}
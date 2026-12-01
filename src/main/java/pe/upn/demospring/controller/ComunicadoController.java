package pe.upn.demospring.controller;

import java.net.URI;
import java.util.List;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.ComunicadoRequest;
import pe.upn.demospring.dto.ComunicadoResponse;
import pe.upn.demospring.dto.FijadoRequest;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.ComunicadoService;

/**
 * Comunicados de la portada.
 * GET /api/comunicados es publico (SecurityConfig); todo lo demas es solo ADMIN.
 */
@RestController
@RequestMapping("/api/comunicados")
@Tag(name = "Comunicados")
public class ComunicadoController {
    private final ComunicadoService servicio;

    public ComunicadoController(ComunicadoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    @Operation(summary = "Publico: comunicados vigentes (fijados primero, maximo 20)")
    public List<ComunicadoResponse> vigentes() {
        return servicio.vigentes();
    }

    @GetMapping("/todos")
    @Operation(summary = "ADMIN: todos los comunicados, incluidos los vencidos y los automaticos")
    public PageResponse<ComunicadoResponse> todos(@ParameterObject Pageable pageable) {
        return servicio.todos(pageable);
    }

    @PostMapping
    public ResponseEntity<ComunicadoResponse> crear(@Valid @RequestBody ComunicadoRequest solicitud) {
        ComunicadoResponse creado = servicio.crear(solicitud);
        return ResponseEntity.created(URI.create("/api/comunicados/" + creado.id())).body(creado);
    }

    @PutMapping("/{id}")
    public ComunicadoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ComunicadoRequest solicitud) {
        return servicio.actualizar(id, solicitud);
    }

    @PatchMapping("/{id}/fijado")
    @Operation(summary = "Fijar o desfijar (los fijados aparecen primero en la portada)")
    public ComunicadoResponse fijar(@PathVariable Long id, @Valid @RequestBody FijadoRequest solicitud) {
        return servicio.fijar(id, solicitud.fijado());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
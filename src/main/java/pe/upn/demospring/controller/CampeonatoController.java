package pe.upn.demospring.controller;

import java.net.URI;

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
import pe.upn.demospring.dto.EstadoRequest;
import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.CampeonatoService;

@RestController
@RequestMapping("/api/campeonatos")
@Tag(name = "Campeonatos")
public class CampeonatoController {
    private final CampeonatoService servicio;

    public CampeonatoController(CampeonatoService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public PageResponse<CampeonatoResponse> obtenerCampeonatos(@ParameterObject Pageable pageable) {
        return servicio.obtenerCampeonatos(pageable);
    }

    @GetMapping("/{id}")
    public CampeonatoResponse obtenerCampeonatoPorId(@PathVariable Long id) {
        return servicio.obtenerCampeonatoPorId(id);
    }

    @PostMapping
    public ResponseEntity<CampeonatoResponse> crearCampeonato(@Valid @RequestBody CampeonatoRequest solicitud) {
        CampeonatoResponse guardado = servicio.crearCampeonato(solicitud);
        return ResponseEntity
                .created(URI.create("/api/campeonatos/" + guardado.id()))
                .body(guardado);
    }

    @PutMapping("/{id}")
    public CampeonatoResponse actualizarCampeonato(@PathVariable Long id, @Valid @RequestBody CampeonatoRequest solicitud) {
        return servicio.actualizarCampeonato(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cancelar un campeonato (unico cambio manual de estado permitido)")
    public CampeonatoResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest solicitud) {
        return servicio.cambiarEstado(id, solicitud.estado());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCampeonato(@PathVariable Long id) {
        servicio.eliminarCampeonato(id);
        return ResponseEntity.noContent().build();
    }
}
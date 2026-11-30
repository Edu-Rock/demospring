package pe.upn.demospring.controller;

import java.net.URI;

import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.CanchaService;

@RestController
@RequestMapping("/api/canchas")
@Tag(name = "Canchas")
public class CanchaController {
    private final CanchaService servicio;

    public CanchaController(CanchaService servicio) {
        this.servicio = servicio;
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

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarCancha(@PathVariable Long id) {
        servicio.eliminarCancha(id);
        return ResponseEntity.noContent().build();
    }
}

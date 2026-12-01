package pe.upn.demospring.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.InscripcionRequest;
import pe.upn.demospring.dto.SolicitudInscripcionResponse;
import pe.upn.demospring.service.InscripcionService;

/** Inscripcion en linea de equipos (cliente con Google). El cliente se identifica por el email de su JWT. */
@RestController
@RequestMapping("/api/mis-inscripciones")
@Tag(name = "Mis inscripciones (cliente)")
public class MisInscripcionesController {
    private final InscripcionService servicio;

    public MisInscripcionesController(InscripcionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public List<SolicitudInscripcionResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return servicio.misInscripciones(correo(jwt));
    }

    @PostMapping
    @Operation(summary = "Inscribir un equipo. Modo DIRECTA → APROBADA (equipo creado); modo APROBACION → PENDIENTE. "
            + "409 si las inscripciones estan cerradas, no hay cupo, el nombre se repite o la cuenta ya inscribio un equipo")
    public ResponseEntity<SolicitudInscripcionResponse> inscribir(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody InscripcionRequest solicitud) {
        SolicitudInscripcionResponse creada = servicio.inscribir(correo(jwt), solicitud);
        return ResponseEntity.created(URI.create("/api/mis-inscripciones/" + creada.id())).body(creada);
    }

    @PatchMapping("/{id}/retirar")
    @Operation(summary = "Retirar una solicitud propia que aun esta PENDIENTE")
    public SolicitudInscripcionResponse retirar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return servicio.retirar(correo(jwt), id);
    }

    private static String correo(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Esta sesion no tiene una cuenta de Google. Inicia sesion con Google para inscribir un equipo");
        }
        return email;
    }
}
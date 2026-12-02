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
import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.dto.PagoResponse;
import pe.upn.demospring.dto.PagoYapeRequest;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.service.ComprobanteService;
import pe.upn.demospring.service.PagoService;
import pe.upn.demospring.service.ReservaService;

/**
 * Reservas del cliente que entro con Google (rol CLIENTE o ADMIN).
 * El cliente se identifica por el claim "email" de su JWT: nunca por un dato del cuerpo,
 * asi nadie puede ver ni cancelar reservas de otra persona.
 */
@RestController
@RequestMapping("/api/mis-reservas")
@Tag(name = "Mis reservas (cliente)")
public class MisReservasController {
    private final ReservaService servicio;
    private final PagoService pagoService;
    private final ComprobanteService comprobanteService;

    public MisReservasController(ReservaService servicio, PagoService pagoService,
            ComprobanteService comprobanteService) {
        this.servicio = servicio;
        this.pagoService = pagoService;
        this.comprobanteService = comprobanteService;
    }

    @GetMapping
    @Operation(summary = "Reservas del usuario de la sesion (las mas recientes primero)")
    public List<ReservaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return servicio.misReservas(correo(jwt));
    }

    @PostMapping
    @Operation(summary = "Reservar en linea: queda PENDIENTE a nombre de la cuenta de Google. 409 si el horario se cruza")
    public ResponseEntity<ReservaResponse> crear(@AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ReservaClienteRequest solicitud) {
        ReservaResponse guardada = servicio.crearReservaCliente(correo(jwt), solicitud);
        return ResponseEntity.created(URI.create("/api/mis-reservas/" + guardada.id())).body(guardada);
    }

    @PatchMapping("/{id}/cancelar")
    @Operation(summary = "Cancelar una reserva propia que aun no empieza (409 si ya empezo)")
    public ReservaResponse cancelar(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return servicio.cancelarMiReserva(correo(jwt), id);
    }

    @PostMapping("/{id}/pagar-yape")
    @Operation(summary = "Pagar con Yape una reserva propia PENDIENTE. 200 siempre que Mercado Pago responda: "
            + "revisar 'aprobado' (true = CONFIRMADA). 409 si ya esta pagada o ya empezo")
    public PagoResponse pagarConYape(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id,
            @Valid @RequestBody PagoYapeRequest solicitud) {
        return pagoService.pagarConYape(correo(jwt), id, solicitud.token());
    }

    @GetMapping("/{id}/comprobante")
    @Operation(summary = "Comprobante de pago (recibo) de una reserva propia ya pagada. 404 si aun no tiene pago")
    public ComprobanteResponse comprobante(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return comprobanteService.deCliente(correo(jwt), id);
    }

    /** El administrador de usuario/clave no tiene correo: sus reservas se gestionan en /api/reservas. */
    private static String correo(Jwt jwt) {
        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "Esta sesion no tiene una cuenta de Google. Inicia sesion con Google para usar Mis reservas");
        }
        return email;
    }
}
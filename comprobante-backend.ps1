# Comprobante de pago (recibo) - backend: escribe los archivos nuevos y modificados en su ruta exacta.
# Uso: cd C:\dev\demospring ; powershell -ExecutionPolicy Bypass -File .\comprobante-backend.ps1
$base = 'C:\dev\demospring'
if (-not (Test-Path "$base\pom.xml")) { Write-Host "No encuentro $base\pom.xml" -ForegroundColor Red; exit 1 }
$utf8 = New-Object System.Text.UTF8Encoding($false)
function Escribir($ruta, $contenido) {
  $destino = Join-Path $base $ruta
  New-Item -ItemType Directory -Force -Path (Split-Path $destino) | Out-Null
  [System.IO.File]::WriteAllText($destino, $contenido, $utf8)
  Write-Host "  OK  $ruta" -ForegroundColor Green
}

Escribir 'src\main\java\pe\upn\demospring\dto\ComprobanteResponse.java' @'
package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Comprobante de pago (recibo interno) de una reserva pagada con Yape o en efectivo.
 * No reemplaza a una boleta de venta electronica de SUNAT.
 *
 * @param numero        serie y correlativo, ej. R001-00000012 (sale del id del pago aprobado)
 * @param fechaEmision  fecha y hora en que se aprobo el pago
 * @param horas         horas alquiladas (ej. 1.5)
 * @param precioHora    precio por hora cobrado (total / horas), aunque luego cambie el precio de la cancha
 * @param metodoPago    YAPE o EFECTIVO
 * @param idOperacion   numero de operacion de Mercado Pago (null en efectivo)
 * @param estadoReserva estado actual de la reserva (CONFIRMADA o CANCELADA si se anulo despues del pago)
 */
public record ComprobanteResponse(
        String numero,
        LocalDateTime fechaEmision,
        Long idReserva,
        String clienteNombre,
        String clienteEmail,
        String clienteTelefono,
        String canchaNombre,
        LocalDate fechaReserva,
        LocalTime horaInicio,
        LocalTime horaFin,
        double horas,
        double precioHora,
        double total,
        String metodoPago,
        String idOperacion,
        String estadoReserva) {
}
'@

Escribir 'src\main\java\pe\upn\demospring\repository\PagoRepository.java' @'
package pe.upn.demospring.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.upn.demospring.entity.Pago;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    /** Intentos de pago de una reserva, del mas reciente al mas antiguo. */
    List<Pago> findByReservaIdOrderByFechaDesc(Long idReserva);

    /** Ultimo pago de una reserva con el estado indicado ("approved" = pago aprobado, del que sale el comprobante). */
    Optional<Pago> findFirstByReservaIdAndEstadoOrderByFechaDesc(Long idReserva, String estado);
}
'@

Escribir 'src\main\java\pe\upn\demospring\service\ComprobanteService.java' @'
package pe.upn.demospring.service;

import java.time.Duration;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.entity.Pago;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.PagoRepository;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Comprobante de pago (recibo interno) de una reserva ya pagada con Yape o en efectivo.
 * - El cliente solo puede ver el comprobante de SUS reservas.
 * - El administrador puede ver el de cualquier reserva.
 * El numero sale del id del pago aprobado (serie R001), asi es unico y correlativo sin otra tabla.
 */
@Service
@Transactional(readOnly = true)
public class ComprobanteService {
    public static final String SERIE = "R001";
    private static final String APROBADO = "approved";

    private final ReservaRepository reservaRepository;
    private final PagoRepository pagoRepository;

    public ComprobanteService(ReservaRepository reservaRepository, PagoRepository pagoRepository) {
        this.reservaRepository = reservaRepository;
        this.pagoRepository = pagoRepository;
    }

    /** GET /api/mis-reservas/{id}/comprobante */
    public ComprobanteResponse deCliente(String email, Long idReserva) {
        String correo = email.trim().toLowerCase(Locale.ROOT);
        Reserva reserva = reservaRepository.findById(idReserva)
                .filter(r -> r.getUsuario() != null && r.getUsuario().getEmail().equals(correo))
                .orElseThrow(() -> new ResourceNotFoundException("No tienes una reserva con id " + idReserva));
        return armar(reserva);
    }

    /** GET /api/reservas/{id}/comprobante (solo ADMIN) */
    public ComprobanteResponse deReserva(Long idReserva) {
        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la reserva con id " + idReserva));
        return armar(reserva);
    }

    /** R001-00000012 */
    public static String numero(Long idPago) {
        return SERIE + "-" + String.format("%08d", idPago);
    }

    private ComprobanteResponse armar(Reserva reserva) {
        Pago pago = pagoRepository.findFirstByReservaIdAndEstadoOrderByFechaDesc(reserva.getId(), APROBADO)
                .orElseThrow(() -> new ResourceNotFoundException("La reserva #" + reserva.getId()
                        + " todavia no tiene un pago registrado: el comprobante se emite cuando se paga"));

        double horas = Duration.between(reserva.getHoraInicio(), reserva.getHoraFin()).toMinutes() / 60.0;
        double total = pago.getMonto();
        double precioHora = horas > 0 ? redondear(total / horas) : total;
        String email = reserva.getUsuario() != null ? reserva.getUsuario().getEmail() : null;

        return new ComprobanteResponse(
                numero(pago.getId()),
                pago.getFecha(),
                reserva.getId(),
                reserva.getClienteNombre(),
                email,
                reserva.getClienteTelefono(),
                reserva.getCancha().getNombre(),
                reserva.getFechaReserva(),
                reserva.getHoraInicio(),
                reserva.getHoraFin(),
                horas,
                precioHora,
                total,
                pago.getMetodo().name(),
                pago.getIdExterno(),
                reserva.getEstadoReserva());
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
'@

Escribir 'src\main\java\pe\upn\demospring\controller\MisReservasController.java' @'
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
'@

Escribir 'src\main\java\pe\upn\demospring\controller\ReservaController.java' @'
package pe.upn.demospring.controller;

import java.net.URI;
import java.time.LocalDate;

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
import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.dto.EstadoRequest;
import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.service.ComprobanteService;
import pe.upn.demospring.service.PagoService;
import pe.upn.demospring.service.ReservaService;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas")
public class ReservaController {
    private final ReservaService servicio;
    private final PagoService pagoService;
    private final ComprobanteService comprobanteService;

    public ReservaController(ReservaService servicio, PagoService pagoService,
            ComprobanteService comprobanteService) {
        this.servicio = servicio;
        this.pagoService = pagoService;
        this.comprobanteService = comprobanteService;
    }

    @GetMapping
    public PageResponse<ReservaResponse> obtenerReservas(@ParameterObject Pageable pageable) {
        return servicio.obtenerReservas(pageable);
    }

    /**
     * Publico: bloques ocupados y libres de una cancha en una fecha.
     * Ejemplo: GET /api/reservas/disponibilidad?idCancha=1&fecha=2026-12-05
     */
    @GetMapping("/disponibilidad")
    public DisponibilidadResponse consultarDisponibilidad(
            @RequestParam Long idCancha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha) {
        return servicio.consultarDisponibilidad(idCancha, fecha);
    }

    @GetMapping("/{id}")
    public ReservaResponse obtenerReservaPorId(@PathVariable Long id) {
        return servicio.obtenerReservaPorId(id);
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> crearReserva(@Valid @RequestBody ReservaRequest solicitud) {
        ReservaResponse guardado = servicio.crearReserva(solicitud);
        return ResponseEntity
                .created(URI.create("/api/reservas/" + guardado.id()))
                .body(guardado);
    }

    @PutMapping("/{id}")
    public ReservaResponse actualizarReserva(@PathVariable Long id, @Valid @RequestBody ReservaRequest solicitud) {
        return servicio.actualizarReserva(id, solicitud);
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambiar solo el estado (PENDIENTE, CONFIRMADA, CANCELADA). Reactivar revisa cruces (409)")
    public ReservaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest solicitud) {
        return servicio.cambiarEstado(id, solicitud.estado());
    }

    @PostMapping("/{id}/pago-efectivo")
    @Operation(summary = "Registrar que el cliente pago en efectivo en el recinto: la reserva queda CONFIRMADA (409 si ya estaba pagada o cancelada)")
    public ReservaResponse registrarPagoEfectivo(@PathVariable Long id) {
        return pagoService.registrarEfectivo(id);
    }

    @GetMapping("/{id}/comprobante")
    @Operation(summary = "Comprobante de pago (recibo) de cualquier reserva pagada con Yape o en efectivo. 404 si aun no tiene pago")
    public ComprobanteResponse comprobante(@PathVariable Long id) {
        return comprobanteService.deReserva(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarReserva(@PathVariable Long id) {
        servicio.eliminarReserva(id);
        return ResponseEntity.noContent().build();
    }
}
'@

Escribir 'src\test\java\pe\upn\demospring\ComprobanteTests.java' @'
package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.ComprobanteResponse;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.PagoRepository;
import pe.upn.demospring.repository.ReservaRepository;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ComprobanteService;
import pe.upn.demospring.service.PagoService;
import pe.upn.demospring.service.ReservaService;

/**
 * Comprobante de pago (recibo) de reservas pagadas con Yape o en efectivo.
 * Usa la pasarela falsa de PagoYapeTests: no se conecta a Mercado Pago.
 */
@SpringBootTest
@Transactional
class ComprobanteTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    AuthService authService;

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    ComprobanteService comprobanteService;

    @Autowired
    ReservaRepository reservaRepository;

    @Autowired
    PagoRepository pagoRepository;

    PagoService pagoService;

    @BeforeEach
    void preparar() {
        pagoService = new PagoService(reservaRepository, pagoRepository, new PagoYapeTests.PasarelaFalsa());
    }

    private CanchaResponse cancha() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Recibo", "SINTETICO", 70.0, null));
    }

    private ReservaResponse reservaDe(String email, String nombre, CanchaResponse c, String inicio, String fin) {
        authService.ingresarConGoogle(new DatosGoogle(email, nombre, null));
        return reservaService.crearReservaCliente(email,
                new ReservaClienteRequest(c.id(), "987654321", MANANA, LocalTime.parse(inicio), LocalTime.parse(fin)));
    }

    @Test
    void pagoConYapeGeneraComprobanteConLosDatosDelCobro() {
        ReservaResponse r = reservaDe("ana@gmail.com", "Ana Perez", cancha(), "18:00", "20:00");
        pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");

        ComprobanteResponse c = comprobanteService.deCliente("Ana@Gmail.com", r.id());

        assertTrue(c.numero().matches("R001-\\d{8}"), "Numero con serie y correlativo: " + c.numero());
        assertEquals(r.id(), c.idReserva());
        assertEquals("Ana Perez", c.clienteNombre());
        assertEquals("ana@gmail.com", c.clienteEmail());
        assertEquals("Cancha Recibo", c.canchaNombre());
        assertEquals(2.0, c.horas());
        assertEquals(70.0, c.precioHora());
        assertEquals(140.0, c.total());
        assertEquals("YAPE", c.metodoPago());
        assertEquals("MP-1001", c.idOperacion());
        assertEquals("CONFIRMADA", c.estadoReserva());
    }

    @Test
    void elComprobanteUsaElPagoAprobadoAunqueAntesHayaUnoRechazado() {
        ReservaResponse r = reservaDe("ana@gmail.com", "Ana Perez", cancha(), "18:00", "19:00");
        pagoService.pagarConYape("ana@gmail.com", r.id(), "rechazado");
        pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");

        ComprobanteResponse c = comprobanteService.deCliente("ana@gmail.com", r.id());

        assertEquals("MP-1001", c.idOperacion());
        assertEquals(70.0, c.total());
    }

    @Test
    void sinPagoNoHayComprobante() {
        ReservaResponse r = reservaDe("ana@gmail.com", "Ana Perez", cancha(), "18:00", "19:00");

        assertThrows(ResourceNotFoundException.class, () -> comprobanteService.deCliente("ana@gmail.com", r.id()));
        assertThrows(ResourceNotFoundException.class, () -> comprobanteService.deReserva(r.id()));
    }

    @Test
    void unClienteNoPuedeVerElComprobanteDeOtro() {
        ReservaResponse r = reservaDe("ana@gmail.com", "Ana Perez", cancha(), "18:00", "19:00");
        pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");
        authService.ingresarConGoogle(new DatosGoogle("luis@gmail.com", "Luis Rojas", null));

        assertThrows(ResourceNotFoundException.class, () -> comprobanteService.deCliente("luis@gmail.com", r.id()));
    }

    @Test
    void cobroEnEfectivoGeneraComprobanteParaElAdministrador() {
        ReservaResponse r = reservaDe("ana@gmail.com", "Ana Perez", cancha(), "18:00", "21:00");
        pagoService.registrarEfectivo(r.id());

        ComprobanteResponse c = comprobanteService.deReserva(r.id());

        assertEquals("EFECTIVO", c.metodoPago());
        assertNull(c.idOperacion());
        assertEquals(3.0, c.horas());
        assertEquals(210.0, c.total());
        assertEquals(70.0, c.precioHora());
    }

    @Test
    void numeroConSerieYCeros() {
        assertEquals("R001-00000012", ComprobanteService.numero(12L));
    }
}
'@

Write-Host "`nListo: 6 archivos escritos." -ForegroundColor Cyan

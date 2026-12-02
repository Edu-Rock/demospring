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
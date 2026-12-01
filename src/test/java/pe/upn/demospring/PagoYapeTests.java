package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.PagoResponse;
import pe.upn.demospring.dto.ReporteResponse;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.pago.MercadoPagoPasarela;
import pe.upn.demospring.pago.PasarelaPagos;
import pe.upn.demospring.pago.ResultadoPago;
import pe.upn.demospring.repository.PagoRepository;
import pe.upn.demospring.repository.ReservaRepository;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.PagoService;
import pe.upn.demospring.service.ReporteService;
import pe.upn.demospring.service.ReservaService;

/**
 * Pagos con Yape (fase 6) SIN conectarse a Mercado Pago: se usa una pasarela falsa que imita
 * los celulares de prueba (token "aprobado" = 111111111; cualquier otro = rechazo).
 */
@SpringBootTest
@Transactional
class PagoYapeTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    /** Pasarela falsa: guarda lo que se le pidio cobrar para revisarlo en las pruebas. */
    static class PasarelaFalsa implements PasarelaPagos {
        final List<Double> montos = new ArrayList<>();
        final List<String> claves = new ArrayList<>();

        @Override
        public ResultadoPago cobrarYape(String tokenYape, double monto, String emailPagador, String descripcion,
                String referencia, String idempotencia) {
            montos.add(monto);
            claves.add(idempotencia);
            return "aprobado".equals(tokenYape)
                    ? new ResultadoPago("approved", "accredited", "MP-1001")
                    : new ResultadoPago("rejected", "cc_rejected_call_for_authorize", "MP-1002");
        }
    }

    @Autowired
    AuthService authService;

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    ReporteService reporteService;

    @Autowired
    ReservaRepository reservaRepository;

    @Autowired
    PagoRepository pagoRepository;

    PasarelaFalsa pasarela;
    PagoService pagoService;

    @BeforeEach
    void preparar() {
        pasarela = new PasarelaFalsa();
        pagoService = new PagoService(reservaRepository, pagoRepository, pasarela);
    }

    /** Reserva PENDIENTE de Ana (S/ 70 x 2 h = S/ 140). */
    private ReservaResponse reservaDeAna(CanchaResponse c, String inicio, String fin) {
        authService.ingresarConGoogle(new DatosGoogle("ana@gmail.com", "Ana Perez", null));
        return reservaService.crearReservaCliente("ana@gmail.com",
                new ReservaClienteRequest(c.id(), null, MANANA, LocalTime.parse(inicio), LocalTime.parse(fin)));
    }

    private CanchaResponse cancha() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Yape", "SINTETICO", 70.0, null));
    }

    @Test
    void pagoAprobadoConfirmaLaReservaYCobraElMontoDelBackend() {
        ReservaResponse r = reservaDeAna(cancha(), "18:00", "20:00");

        PagoResponse pago = pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");

        assertTrue(pago.aprobado());
        assertEquals("CONFIRMADA", pago.reserva().estadoReserva());
        assertEquals("YAPE", pago.reserva().metodoPago());
        assertEquals(List.of(140.0), pasarela.montos, "El monto sale de la reserva, no del navegador");
        assertEquals(1, pagoRepository.findByReservaIdOrderByFechaDesc(r.id()).size());
    }

    @Test
    void pagoRechazadoDejaLaReservaPendienteYExplicaElMotivo() {
        ReservaResponse r = reservaDeAna(cancha(), "18:00", "19:00");

        PagoResponse pago = pagoService.pagarConYape("ana@gmail.com", r.id(), "token-111111112");

        assertFalse(pago.aprobado());
        assertEquals("PENDIENTE", pago.reserva().estadoReserva());
        assertTrue(pago.mensaje().contains("Yape no autorizó"));
        // El intento rechazado tambien queda registrado; luego puede reintentar y aprobarse
        assertTrue(pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado").aprobado());
        assertEquals(2, pagoRepository.findByReservaIdOrderByFechaDesc(r.id()).size());
    }

    @Test
    void nadiePagaUnaReservaAjenaNiPagaDosVeces() {
        ReservaResponse r = reservaDeAna(cancha(), "18:00", "19:00");
        authService.ingresarConGoogle(new DatosGoogle("luis@gmail.com", "Luis", null));

        assertThrows(ResourceNotFoundException.class,
                () -> pagoService.pagarConYape("luis@gmail.com", r.id(), "aprobado"));

        pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");
        assertThrows(IllegalStateException.class,
                () -> pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado"));
        assertEquals(1, pasarela.montos.size(), "El segundo intento no llega a Mercado Pago");
    }

    @Test
    void reservaPagadaConYapeNoSeCancelaDesdeLaWeb() {
        ReservaResponse r = reservaDeAna(cancha(), "18:00", "19:00");
        pagoService.pagarConYape("ana@gmail.com", r.id(), "aprobado");

        assertThrows(IllegalStateException.class, () -> reservaService.cancelarMiReserva("ana@gmail.com", r.id()));
    }

    @Test
    void adminRegistraPagoEnEfectivo() {
        CanchaResponse c = cancha();
        ReservaResponse r = reservaDeAna(c, "18:00", "19:00");

        ReservaResponse pagada = pagoService.registrarEfectivo(r.id());
        assertEquals("CONFIRMADA", pagada.estadoReserva());
        assertEquals("EFECTIVO", pagada.metodoPago());
        assertThrows(IllegalStateException.class, () -> pagoService.registrarEfectivo(r.id()));
    }

    @Test
    void reporteSeparaYapeEfectivoYPorCobrar() {
        CanchaResponse c = cancha();
        ReservaResponse yape = reservaDeAna(c, "08:00", "10:00");      // 140 con Yape
        reservaDeAna(c, "10:00", "11:00");                               // 70 por cobrar
        reservaService.crearReserva(new ReservaRequest(c.id(), "Por telefono", null, MANANA,
                LocalTime.parse("12:00"), LocalTime.parse("13:00"), null)); // 70 confirmada por el admin
        pagoService.pagarConYape("ana@gmail.com", yape.id(), "aprobado");

        ReporteResponse reporte = reporteService.resumen(MANANA, MANANA);
        Map<String, Double> ingresos = reporte.porMetodo().stream()
                .collect(Collectors.toMap(ReporteResponse.PorMetodo::metodo, ReporteResponse.PorMetodo::ingresos));
        assertEquals(140.0, ingresos.get("YAPE"));
        assertEquals(70.0, ingresos.get("EFECTIVO"));
        assertEquals(70.0, ingresos.get("POR_COBRAR"));
    }

    @Test
    void sinAccessTokenNoSeIntentaCobrar() {
        MercadoPagoPasarela sinConfigurar = new MercadoPagoPasarela("");
        assertThrows(IllegalStateException.class,
                () -> sinConfigurar.cobrarYape("t", 10.0, "a@gmail.com", "x", "1", "k"));
    }
}
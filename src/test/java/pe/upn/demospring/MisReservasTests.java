package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Reservas en linea del cliente que entro con Google. Corren sobre H2. */
@SpringBootTest
@Transactional
class MisReservasTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    AuthService authService;

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    private CanchaResponse cancha() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Online", "SINTETICO", 70.0, null));
    }

    private void cliente(String email, String nombre) {
        authService.ingresarConGoogle(new DatosGoogle(email, nombre, null));
    }

    private ReservaClienteRequest pedido(Long idCancha, String inicio, String fin) {
        return new ReservaClienteRequest(idCancha, "987654321", MANANA, LocalTime.parse(inicio), LocalTime.parse(fin));
    }

    @Test
    void reservaDelClienteQuedaPendienteASuNombreYSoloLaVeEl() {
        CanchaResponse c = cancha();
        cliente("ana@gmail.com", "Ana Perez");
        cliente("luis@gmail.com", "Luis Rojas");

        ReservaResponse r = reservaService.crearReservaCliente("ana@gmail.com", pedido(c.id(), "18:00", "20:00"));
        assertEquals("PENDIENTE", r.estadoReserva());
        assertEquals("Ana Perez", r.clienteNombre());
        assertEquals(140.0, r.totalPago());

        // Una reserva hecha por el administrador no aparece en "Mis reservas" de nadie
        reservaService.crearReserva(new ReservaRequest(c.id(), "Por telefono", null, MANANA,
                LocalTime.parse("21:00"), LocalTime.parse("22:00"), null));

        assertEquals(1, reservaService.misReservas("ana@gmail.com").size());
        assertTrue(reservaService.misReservas("luis@gmail.com").isEmpty());
    }

    @Test
    void reservaDelClienteTambienRespetaLosCruces() {
        CanchaResponse c = cancha();
        cliente("ana@gmail.com", "Ana Perez");
        reservaService.crearReserva(new ReservaRequest(c.id(), "Por telefono", null, MANANA,
                LocalTime.parse("18:00"), LocalTime.parse("20:00"), null));

        assertThrows(IllegalStateException.class,
                () -> reservaService.crearReservaCliente("ana@gmail.com", pedido(c.id(), "19:00", "20:00")));
    }

    @Test
    void clienteSoloCancelaSusPropiasReservas() {
        CanchaResponse c = cancha();
        cliente("ana@gmail.com", "Ana Perez");
        cliente("luis@gmail.com", "Luis Rojas");
        ReservaResponse deAna = reservaService.crearReservaCliente("ana@gmail.com", pedido(c.id(), "18:00", "19:00"));

        // Luis no puede cancelar la de Ana (404: ni siquiera se revela que existe)
        assertThrows(ResourceNotFoundException.class,
                () -> reservaService.cancelarMiReserva("luis@gmail.com", deAna.id()));

        assertEquals("CANCELADA", reservaService.cancelarMiReserva("ana@gmail.com", deAna.id()).estadoReserva());
        // Cancelarla otra vez es un conflicto
        assertThrows(IllegalStateException.class,
                () -> reservaService.cancelarMiReserva("ana@gmail.com", deAna.id()));
    }
}
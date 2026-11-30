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
import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Pruebas de reglas de negocio. Corren sobre H2 (src/test/resources/application.properties). */
@SpringBootTest
@Transactional
class ReservaServiceTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    private CanchaResponse cancha(String nombre, double precio, String estado) {
        return canchaService.crearCancha(new CanchaRequest(nombre, "SINTETICO", precio, estado));
    }

    private ReservaRequest reserva(Long idCancha, String inicio, String fin, String estado) {
        return new ReservaRequest(idCancha, "Cliente Prueba", "999888777",
                MANANA, LocalTime.parse(inicio), LocalTime.parse(fin), estado);
    }

    private ReservaRequest reserva(Long idCancha, String inicio, String fin) {
        return reserva(idCancha, inicio, fin, null);
    }

    @Test
    void totalPagoSeCalculaEnElBackend() {
        CanchaResponse c = cancha("Cancha 1", 50.0, null);
        ReservaResponse r = reservaService.crearReserva(reserva(c.id(), "18:00", "20:00"));
        assertEquals(100.0, r.totalPago());
        assertEquals("Cancha 1", r.canchaNombre());
        assertEquals("CONFIRMADA", r.estadoReserva());
    }

    @Test
    void rechazaHorariosCruzados() {
        CanchaResponse c = cancha("Cancha 2", 40.0, null);
        reservaService.crearReserva(reserva(c.id(), "10:00", "12:00"));
        assertThrows(IllegalStateException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "11:00", "13:00")));
    }

    @Test
    void reservaCanceladaLiberaElHorario() {
        CanchaResponse c = cancha("Cancha 3", 40.0, null);
        ReservaResponse r = reservaService.crearReserva(reserva(c.id(), "10:00", "11:00"));
        reservaService.actualizarReserva(r.id(), reserva(c.id(), "10:00", "11:00", "cancelada"));
        ReservaResponse nueva = reservaService.crearReserva(reserva(c.id(), "10:00", "11:00"));
        assertEquals("CONFIRMADA", nueva.estadoReserva());
    }

    @Test
    void rechazaCanchaInexistenteYHorasInvalidas() {
        assertThrows(ResourceNotFoundException.class,
                () -> reservaService.crearReserva(reserva(9999L, "10:00", "11:00")));
        CanchaResponse c = cancha("Cancha 4", 30.0, null);
        assertThrows(IllegalArgumentException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "12:00", "11:00")));
    }

    @Test
    void soloPermiteHorasExactasYDentroDelHorarioDeAtencion() {
        CanchaResponse c = cancha("Cancha 5", 30.0, null);
        assertThrows(IllegalArgumentException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "18:00", "20:30")));
        assertThrows(IllegalArgumentException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "06:00", "07:00")));
    }

    @Test
    void noPermiteReservarCanchaEnMantenimiento() {
        CanchaResponse c = cancha("Cancha 6", 30.0, "mantenimiento");
        assertEquals("MANTENIMIENTO", c.estado());
        assertThrows(IllegalStateException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "09:00", "10:00")));
    }

    @Test
    void rechazaEstadosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> cancha("Cancha 7", 30.0, "ROTA"));
        CanchaResponse c = cancha("Cancha 8", 30.0, null);
        assertThrows(IllegalArgumentException.class,
                () -> reservaService.crearReserva(reserva(c.id(), "09:00", "10:00", "PAGADA")));
    }

    @Test
    void disponibilidadMuestraOcupadosYLibres() {
        CanchaResponse c = cancha("Cancha 9", 30.0, null);
        reservaService.crearReserva(reserva(c.id(), "18:00", "20:00"));
        DisponibilidadResponse d = reservaService.consultarDisponibilidad(c.id(), MANANA);
        assertEquals(1, d.ocupados().size());
        // 08:00-23:00 son 15 bloques de 1 hora; 2 estan ocupados
        assertEquals(13, d.libres().size());
        assertTrue(d.libres().stream().noneMatch(b -> b.horaInicio().equals(LocalTime.of(18, 0))));
    }

    @Test
    void noPermiteEliminarCanchaConReservas() {
        CanchaResponse c = cancha("Cancha 10", 30.0, null);
        reservaService.crearReserva(reserva(c.id(), "09:00", "10:00"));
        assertThrows(IllegalStateException.class, () -> canchaService.eliminarCancha(c.id()));
    }
}

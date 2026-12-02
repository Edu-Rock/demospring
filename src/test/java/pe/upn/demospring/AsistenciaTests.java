package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.InasistenciasResponse;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.entity.CodigoReserva;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.AsistenciaService;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Codigo de reserva (CG-XXXXXX), check-in en el recinto y reporte de inasistencias. */
@SpringBootTest
@Transactional
class AsistenciaTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    AsistenciaService asistenciaService;

    @Autowired
    AuthService authService;

    private CanchaResponse cancha() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Check-in", "SINTETICO", 60.0, null));
    }

    /** Reserva del administrador: nace CONFIRMADA. */
    private ReservaResponse reserva(CanchaResponse c, String inicio, String fin) {
        return reservaService.crearReserva(new ReservaRequest(c.id(), "Juan Perez", "999888777", MANANA,
                LocalTime.parse(inicio), LocalTime.parse(fin), null));
    }

    private static LocalDateTime mananaA(String hora) {
        return LocalDateTime.of(MANANA, LocalTime.parse(hora));
    }

    @Test
    void cadaReservaNuevaTieneUnCodigoUnico() {
        CanchaResponse c = cancha();
        ReservaResponse a = reserva(c, "10:00", "11:00");
        ReservaResponse b = reserva(c, "11:00", "12:00");

        assertTrue(a.codigo().matches("CG-[A-HJ-NP-Z2-9]{6}"), "Formato del codigo: " + a.codigo());
        assertNotEquals(a.codigo(), b.codigo());
    }

    @Test
    void elCodigoSeAceptaEnMinusculasSinPrefijoOComoUrl() {
        assertEquals("CG-7KX9M2", CodigoReserva.normalizar(" cg-7kx9m2 "));
        assertEquals("CG-7KX9M2", CodigoReserva.normalizar("7KX9M2"));
        assertEquals("CG-7KX9M2", CodigoReserva.normalizar("https://x.onrender.com/admin/check-in?codigo=CG-7KX9M2"));
    }

    @Test
    void checkInRegistraLaLlegadaSoloUnaVez() {
        ReservaResponse r = reserva(cancha(), "18:00", "20:00");

        ReservaResponse vista = asistenciaService.buscarPorCodigo(r.codigo().toLowerCase());
        assertEquals(r.id(), vista.id());

        ReservaResponse llegada = asistenciaService.registrarAsistencia(r.codigo(), mananaA("17:52"));
        assertNotNull(llegada.fechaAsistencia());
        assertEquals(mananaA("17:52"), llegada.fechaAsistencia());

        IllegalStateException otraVez = assertThrows(IllegalStateException.class,
                () -> asistenciaService.registrarAsistencia(r.codigo(), mananaA("18:05")));
        assertTrue(otraVez.getMessage().contains("17:52"));
    }

    @Test
    void noPermiteCheckInDeOtroDia() {
        ReservaResponse r = reserva(cancha(), "18:00", "19:00");

        assertThrows(IllegalStateException.class,
                () -> asistenciaService.registrarAsistencia(r.codigo(), mananaA("18:00").minusDays(1)));
    }

    @Test
    void noPermiteCheckInDeReservaPendienteNiCancelada() {
        CanchaResponse c = cancha();
        authService.ingresarConGoogle(new DatosGoogle("ana@gmail.com", "Ana Perez", null));
        ReservaResponse pendiente = reservaService.crearReservaCliente("ana@gmail.com",
                new ReservaClienteRequest(c.id(), null, MANANA, LocalTime.of(9, 0), LocalTime.of(10, 0)));
        ReservaResponse cancelada = reserva(c, "12:00", "13:00");
        reservaService.cambiarEstado(cancelada.id(), "CANCELADA");

        IllegalStateException sinPago = assertThrows(IllegalStateException.class,
                () -> asistenciaService.registrarAsistencia(pendiente.codigo(), mananaA("08:55")));
        assertTrue(sinPago.getMessage().contains("pendiente de pago"));
        assertThrows(IllegalStateException.class,
                () -> asistenciaService.registrarAsistencia(cancelada.codigo(), mananaA("11:55")));
    }

    @Test
    void codigoInexistenteDa404() {
        assertThrows(ResourceNotFoundException.class, () -> asistenciaService.buscarPorCodigo("CG-ZZZZZZ"));
    }

    @Test
    void reporteCuentaLasReservasTerminadasSinCheckIn() {
        CanchaResponse c = cancha();
        ReservaResponse llego = reserva(c, "10:00", "11:00");
        ReservaResponse falto = reserva(c, "12:00", "13:00");
        reserva(c, "21:00", "22:00"); // todavia no termina a las 14:00: no cuenta
        asistenciaService.registrarAsistencia(llego.codigo(), mananaA("09:58"));

        InasistenciasResponse reporte = asistenciaService.inasistencias(MANANA, MANANA, mananaA("14:00"));

        assertEquals(2, reporte.reservasTerminadas());
        assertEquals(1, reporte.asistidas());
        assertEquals(1, reporte.inasistencias());
        assertEquals(50.0, reporte.porcentajeInasistencia());
        assertEquals(falto.id(), reporte.detalle().get(0).id());
    }
}

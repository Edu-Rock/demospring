package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.util.ServletRequestPathUtils;

import pe.upn.demospring.dto.CambioEstadoCanchaResponse;
import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Pruebas de los PATCH .../estado (cambio parcial). Corren sobre H2. */
@SpringBootTest
@Transactional
class EstadosPatchTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    @Qualifier("corsConfigurationSource")
    CorsConfigurationSource corsConfigurationSource;

    private CanchaResponse cancha() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Patch", "SINTETICO", 80.0, null));
    }

    private ReservaResponse reserva(Long idCancha, LocalDate fecha, String inicio, String fin) {
        return reservaService.crearReserva(new ReservaRequest(idCancha, "Cliente", null,
                fecha, LocalTime.parse(inicio), LocalTime.parse(fin), null));
    }

    // ---------- Canchas ----------

    @Test
    void canchaEnMantenimientoInformaReservasFuturasAfectadas() {
        CanchaResponse c = cancha();
        reserva(c.id(), MANANA, "18:00", "20:00");
        reserva(c.id(), MANANA.plusDays(1), "10:00", "11:00");

        CambioEstadoCanchaResponse r = canchaService.cambiarEstado(c.id(), "mantenimiento");
        assertEquals("MANTENIMIENTO", r.cancha().estado());
        assertEquals(2, r.reservasFuturasAfectadas());

        assertEquals(0, canchaService.cambiarEstado(c.id(), "DISPONIBLE").reservasFuturasAfectadas());
    }

    @Test
    void estadoDeCanchaInvalidoDa400() {
        CanchaResponse c = cancha();
        assertThrows(IllegalArgumentException.class, () -> canchaService.cambiarEstado(c.id(), "ROTA"));
    }

    @Test
    void patchDeCanchaNoTocaLosDemasCampos() {
        CanchaResponse c = cancha();
        CanchaResponse despues = canchaService.cambiarEstado(c.id(), "INACTIVA").cancha();
        assertEquals(c.nombre(), despues.nombre());
        assertEquals(c.precioHora(), despues.precioHora());
        assertEquals("INACTIVA", despues.estado());
    }

    // ---------- Reservas ----------

    @Test
    void cancelarYReactivarReserva() {
        CanchaResponse c = cancha();
        ReservaResponse r = reserva(c.id(), MANANA, "18:00", "20:00");

        assertEquals("CANCELADA", reservaService.cambiarEstado(r.id(), "cancelada").estadoReserva());
        assertEquals("CONFIRMADA", reservaService.cambiarEstado(r.id(), "CONFIRMADA").estadoReserva());
    }

    @Test
    void reactivarSiAlguienOcupoElHorarioDa409() {
        CanchaResponse c = cancha();
        ReservaResponse r = reserva(c.id(), MANANA, "18:00", "20:00");
        reservaService.cambiarEstado(r.id(), "CANCELADA");
        reserva(c.id(), MANANA, "19:00", "20:00"); // otro cliente toma parte del horario liberado

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> reservaService.cambiarEstado(r.id(), "CONFIRMADA"));
        assertTrue(ex.getMessage().contains("No se puede reactivar"));
    }

    @Test
    void reactivarConCanchaEnMantenimientoDa409() {
        CanchaResponse c = cancha();
        ReservaResponse r = reserva(c.id(), MANANA, "18:00", "20:00");
        reservaService.cambiarEstado(r.id(), "CANCELADA");
        canchaService.cambiarEstado(c.id(), "MANTENIMIENTO");

        assertThrows(IllegalStateException.class, () -> reservaService.cambiarEstado(r.id(), "CONFIRMADA"));
    }

    // ---------- Campeonatos ----------

    @Test
    void campeonatoSoloSePuedeCancelarManualmente() {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Patch", LocalDate.now(), null, null, null));

        assertThrows(IllegalArgumentException.class, () -> campeonatoService.cambiarEstado(c.id(), "EN_CURSO"));
        assertEquals("CANCELADO", campeonatoService.cambiarEstado(c.id(), "cancelado").estado());
    }

    // ---------- CORS ----------

    @Test
    void corsPermitePatchDesdeAngular() {
        MockHttpServletRequest peticion = new MockHttpServletRequest("PATCH", "/api/canchas/1/estado");
        ServletRequestPathUtils.parseAndCache(peticion);
        CorsConfiguration config = corsConfigurationSource.getCorsConfiguration(peticion);
        assertTrue(config.getAllowedMethods().contains("PATCH"));
        assertTrue(config.getAllowedOrigins().contains("http://localhost:4200"));
    }
}
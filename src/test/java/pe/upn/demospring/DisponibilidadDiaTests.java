package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.DisponibilidadDiaResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Pruebas de la fase 3: detalles de cancha y resumen del día para las tarjetas. Corren sobre H2. */
@SpringBootTest
@Transactional
class DisponibilidadDiaTests {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final LocalDate MANANA = LocalDate.now(LIMA).plusDays(1);

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    private DisponibilidadDiaResponse resumen(LocalDate fecha, Long idCancha) {
        return reservaService.resumenDelDia(fecha).stream()
                .filter(d -> d.idCancha().equals(idCancha))
                .findFirst().orElseThrow();
    }

    @Test
    void guardaDetallesYCompletaCapacidadSegunModalidad() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha F7", "SINTETICO", 80.0, null,
                "https://ejemplo.pe/cancha.jpg", "futbol 7", null));
        assertEquals("FUTBOL_7", c.modalidad());
        assertEquals(Integer.valueOf(14), c.capacidadJugadores());
        assertEquals("https://ejemplo.pe/cancha.jpg", c.imagenUrl());
    }

    @Test
    void laFormaAnteriorSinDetallesSigueFuncionando() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Simple", "NATURAL", 60.0, null));
        assertNull(c.modalidad());
        assertNull(c.imagenUrl());
    }

    @Test
    void modalidadInvalidaDa400() {
        assertThrows(IllegalArgumentException.class, () -> canchaService.crearCancha(
                new CanchaRequest("X", "SINTETICO", 50.0, null, null, "futbol 4", null)));
    }

    @Test
    void resumenCuentaHorasReservadasLibresYProximoHorario() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Resumen", "SINTETICO", 80.0, null));
        reservaService.crearReserva(new ReservaRequest(c.id(), "Ana", null, MANANA,
                LocalTime.of(8, 0), LocalTime.of(9, 0), null));
        reservaService.crearReserva(new ReservaRequest(c.id(), "Luis", null, MANANA,
                LocalTime.of(18, 0), LocalTime.of(20, 0), null));

        DisponibilidadDiaResponse d = resumen(MANANA, c.id());
        assertEquals(15, d.horasTotales());
        assertEquals(3, d.horasReservadas());
        assertEquals(12, d.horasLibres());
        assertEquals(LocalTime.of(9, 0), d.proximoLibre());
    }

    @Test
    void canchaEnMantenimientoNoOfreceHorarios() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Cerrada", "SINTETICO", 80.0, "MANTENIMIENTO"));
        DisponibilidadDiaResponse d = resumen(MANANA, c.id());
        assertEquals(0, d.horasLibres());
        assertNull(d.proximoLibre());
    }

    @Test
    void hoyNoOfreceHorariosQueYaPasaron() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Hoy", "SINTETICO", 80.0, null));
        DisponibilidadDiaResponse d = resumen(LocalDate.now(LIMA), c.id());
        if (d.proximoLibre() != null) {
            // Se compara con la hora en punto actual (sin restar horas: a las 00:08, "ahora - 1 h" daba 23:08 del dia anterior)
            assertFalse(d.proximoLibre().isBefore(LocalTime.now(LIMA).truncatedTo(ChronoUnit.HOURS)));
        }
        List<DisponibilidadDiaResponse> todas = reservaService.resumenDelDia(LocalDate.now(LIMA));
        assertTrue(todas.stream().allMatch(x -> x.horasLibres() + x.horasReservadas() <= x.horasTotales()));
    }
}
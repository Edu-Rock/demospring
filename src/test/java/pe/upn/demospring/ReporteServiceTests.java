package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.ReporteResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReporteService;
import pe.upn.demospring.service.ReservaService;

/** Pruebas de la fase 4 (reportes). Usan fechas futuras porque no se pueden crear reservas en el pasado. */
@SpringBootTest
@Transactional
class ReporteServiceTests {

    // Lejos en el futuro para no mezclarse con datos de otras pruebas
    private static final LocalDate D1 = LocalDate.now(ZoneId.of("America/Lima")).plusYears(5).withDayOfMonth(10);
    private static final LocalDate D2 = D1.plusDays(1);

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    ReporteService reporteService;

    private ReservaResponse reservar(Long idCancha, String cliente, String tel, LocalDate fecha, int desde, int hasta) {
        return reservaService.crearReserva(new ReservaRequest(idCancha, cliente, tel, fecha,
                LocalTime.of(desde, 0), LocalTime.of(hasta, 0), null));
    }

    private ReporteResponse escenario() {
        CanchaResponse a = canchaService.crearCancha(new CanchaRequest("Rep Norte", "SINTETICO", 80.0, null));
        CanchaResponse b = canchaService.crearCancha(new CanchaRequest("Rep Arena", "NATURAL", 100.0, null));
        reservar(a.id(), "Ana Perez", "999", D1, 18, 20);   // 160
        reservar(a.id(), "ana  perez", "999", D2, 18, 19);  // 80
        reservar(b.id(), "Luis Soto", null, D1, 10, 11);    // 100
        ReservaResponse cancelada = reservar(b.id(), "Pepe", null, D2, 20, 21);
        reservaService.cambiarEstado(cancelada.id(), "CANCELADA");
        return reporteService.resumen(D1, D2);
    }

    @Test
    void indicadoresSoloCuentanReservasNoCanceladas() {
        ReporteResponse.Indicadores k = escenario().indicadores();
        assertEquals(340.0, k.ingresos());
        assertEquals(3, k.reservas());
        assertEquals(4, k.horasReservadas());
        assertEquals(113.33, k.ticketPromedio());
        assertEquals(1, k.canceladas());
        assertEquals(25.0, k.tasaCancelacion());
        assertTrue(k.ocupacion() > 0 && k.ocupacion() < 100);
    }

    @Test
    void agrupaPorCanchaYPorClienteSinImportarMayusculasNiEspacios() {
        ReporteResponse r = escenario();
        ReporteResponse.PorCancha norte = r.porCancha().stream()
                .filter(c -> c.cancha().equals("Rep Norte")).findFirst().orElseThrow();
        assertEquals(240.0, norte.ingresos());
        assertEquals(3, norte.horas());

        ReporteResponse.Cliente top = r.clientesFrecuentes().get(0);
        assertEquals(2, top.reservas());
        assertEquals(240.0, top.gasto());
    }

    @Test
    void mapaDeCalorCuentaCadaHoraReservada() {
        ReporteResponse r = escenario();
        int dia = D1.getDayOfWeek().getValue() - 1;
        int indice18 = r.mapaCalor().horas().indexOf(18);
        int indice19 = r.mapaCalor().horas().indexOf(19);
        assertEquals(Integer.valueOf(1), r.mapaCalor().valores().get(dia).get(indice18));
        assertEquals(Integer.valueOf(1), r.mapaCalor().valores().get(dia).get(indice19));
        assertEquals(7, r.mapaCalor().dias().size());
    }

    @Test
    void csvIncluyeCanceladasYEscapaPuntoYComa() {
        CanchaResponse a = canchaService.crearCancha(new CanchaRequest("Rep CSV", "SINTETICO", 50.0, null));
        reservar(a.id(), "Soto; Luis", null, D1, 9, 10);
        String csv = reporteService.csv(D1, D2);
        assertTrue(csv.startsWith("﻿id;fecha;"));
        assertTrue(csv.contains("\"Soto; Luis\""));
    }

    @Test
    void validaElRangoDeFechas() {
        assertThrows(IllegalArgumentException.class, () -> reporteService.resumen(D2, D1));
        assertThrows(IllegalArgumentException.class, () -> reporteService.resumen(D1, D1.plusDays(400)));
    }
}
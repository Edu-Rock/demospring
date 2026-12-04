package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ReservaService;

/** Precio por franja horaria: normal antes de las 18:00 entre semana; hora punta despues y los fines de semana. */
@SpringBootTest
@Transactional
class TarifaHorariaTests {

    /** Proximo miercoles y proximo sabado (siempre en el futuro). */
    private static final LocalDate MIERCOLES = LocalDate.now().plusDays(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.WEDNESDAY));
    private static final LocalDate SABADO = LocalDate.now().plusDays(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY));

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    private CanchaResponse canchaConPunta() {
        return canchaService.crearCancha(new CanchaRequest("Cancha Franja", "SINTETICO", 80.0, null,
                null, "futbol 7", null, 100.0));
    }

    private ReservaResponse reservar(Long idCancha, LocalDate fecha, String inicio, String fin) {
        return reservaService.crearReserva(new ReservaRequest(idCancha, "Cliente Franja", null, fecha,
                LocalTime.parse(inicio), LocalTime.parse(fin), null));
    }

    @Test
    void entreSemanaElTotalSeCalculaPorTramo() {
        CanchaResponse c = canchaConPunta();
        assertEquals(100.0, c.precioHoraPunta());

        assertEquals(160.0, reservar(c.id(), MIERCOLES, "10:00", "12:00").totalPago()); // 2 h normales
        assertEquals(180.0, reservar(c.id(), MIERCOLES, "17:00", "19:00").totalPago()); // 80 + 100
        assertEquals(200.0, reservar(c.id(), MIERCOLES, "20:00", "22:00").totalPago()); // 2 h punta
    }

    @Test
    void elFinDeSemanaTodoElDiaEsHoraPunta() {
        CanchaResponse c = canchaConPunta();
        assertEquals(200.0, reservar(c.id(), SABADO, "09:00", "11:00").totalPago());
    }

    @Test
    void sinPrecioDePuntaSeCobraSiempreElNormal() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Plana", "SINTETICO", 70.0, null));
        assertNull(c.precioHoraPunta());
        assertEquals(210.0, reservar(c.id(), SABADO, "18:00", "21:00").totalPago());
    }

    @Test
    void laDisponibilidadTraeElPrecioDeCadaBloqueLibre() {
        CanchaResponse c = canchaConPunta();
        DisponibilidadResponse miercoles = reservaService.consultarDisponibilidad(c.id(), MIERCOLES);
        DisponibilidadResponse sabado = reservaService.consultarDisponibilidad(c.id(), SABADO);

        assertEquals(LocalTime.of(18, 0), miercoles.horaPuntaDesde());
        assertFalse(miercoles.puntaTodoElDia());
        assertTrue(sabado.puntaTodoElDia());
        assertEquals(80.0, precioDelBloque(miercoles, 17));
        assertEquals(100.0, precioDelBloque(miercoles, 18));
        assertEquals(100.0, precioDelBloque(sabado, 9));
    }

    private static Double precioDelBloque(DisponibilidadResponse d, int hora) {
        return d.libres().stream()
                .filter(b -> b.horaInicio().getHour() == hora)
                .findFirst().orElseThrow().precio();
    }
}

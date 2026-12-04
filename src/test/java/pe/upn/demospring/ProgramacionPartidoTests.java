package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.DisponibilidadResponse.Bloque;
import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.ProgramacionRequest;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.repository.ReservaRepository;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.EquipoService;
import pe.upn.demospring.service.ProgramacionPartidoService;
import pe.upn.demospring.service.ReservaService;
import pe.upn.demospring.service.TorneoService;

/** Mejora 4: al programar un partido, su cancha se ve ocupada por el torneo y nadie mas puede reservarla. */
@SpringBootTest
@Transactional
class ProgramacionPartidoTests {

    private static final LocalDate MANANA = LocalDate.now().plusDays(1);

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    TorneoService torneoService;

    @Autowired
    CanchaService canchaService;

    @Autowired
    ReservaService reservaService;

    @Autowired
    ProgramacionPartidoService programacionService;

    @Autowired
    ReservaRepository reservaRepository;

    private CampeonatoResponse campeonato;
    private CanchaResponse cancha;

    /** Campeonato de 8 equipos con su fixture generado; devuelve el primer partido. */
    private PartidoResponse primerPartido() {
        campeonato = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Verano", LocalDate.now(), null, null, null));
        for (int i = 1; i <= 8; i++) {
            equipoService.inscribirEquipo(campeonato.id(), new EquipoRequest("Equipo " + i, null, null, null));
        }
        cancha = canchaService.crearCancha(new CanchaRequest("Cancha Torneo", "SINTETICO", 80.0, null));
        return torneoService.generarFixture(campeonato.id()).get(0);
    }

    private ProgramacionRequest horario(String inicio, String fin) {
        return new ProgramacionRequest(cancha.id(), MANANA, LocalTime.parse(inicio), LocalTime.parse(fin));
    }

    private List<Bloque> ocupados() {
        return reservaService.consultarDisponibilidad(cancha.id(), MANANA).ocupados();
    }

    @Test
    void elPartidoProgramadoOcupaLaCanchaComoTorneo() {
        PartidoResponse p = primerPartido();

        PartidoResponse programado = programacionService.programar(p.id(), horario("09:00", "10:00"));

        assertEquals(cancha.id(), programado.idCancha());
        assertEquals("Cancha Torneo", programado.cancha());
        assertEquals(LocalTime.of(9, 0), programado.horaInicio());
        Bloque bloque = ocupados().get(0);
        assertEquals("TORNEO", bloque.motivo());
        assertTrue(bloque.detalle().startsWith("Copa Verano: "), bloque.detalle());
        assertTrue(bloque.detalle().contains(" vs "));

        DisponibilidadResponse d = reservaService.consultarDisponibilidad(cancha.id(), MANANA);
        assertTrue(d.libres().stream().noneMatch(b -> b.horaInicio().equals(LocalTime.of(9, 0))));
    }

    @Test
    void nadieMasPuedeReservarElHorarioDelPartido() {
        PartidoResponse p = primerPartido();
        programacionService.programar(p.id(), horario("09:00", "11:00"));

        assertThrows(IllegalStateException.class, () -> reservaService.crearReserva(new ReservaRequest(cancha.id(),
                "Cliente", null, MANANA, LocalTime.of(10, 0), LocalTime.of(11, 0), null)));
    }

    @Test
    void reprogramarLiberaElHorarioAnteriorYQuitarLoLiberaTodo() {
        PartidoResponse p = primerPartido();
        programacionService.programar(p.id(), horario("09:00", "10:00"));

        programacionService.programar(p.id(), horario("15:00", "16:00"));
        assertEquals(1, ocupados().size());
        assertEquals(LocalTime.of(15, 0), ocupados().get(0).horaInicio());

        PartidoResponse sinHorario = programacionService.quitarProgramacion(p.id());
        assertNull(sinHorario.idCancha());
        assertTrue(ocupados().isEmpty());
    }

    @Test
    void elHorarioDelTorneoNoSeBorraNiCancelaDesdeReservas() {
        PartidoResponse p = primerPartido();
        programacionService.programar(p.id(), horario("09:00", "10:00"));
        Long idReserva = reservaRepository.findAll().stream()
                .filter(r -> r.esDeTorneo()).findFirst().orElseThrow().getId();

        assertThrows(IllegalStateException.class, () -> reservaService.eliminarReserva(idReserva));
        assertThrows(IllegalStateException.class, () -> reservaService.cambiarEstado(idReserva, "CANCELADA"));
    }

    @Test
    void eliminarElCampeonatoLiberaLosHorariosDeSusPartidos() {
        PartidoResponse p = primerPartido();
        programacionService.programar(p.id(), horario("09:00", "10:00"));

        campeonatoService.eliminarCampeonato(campeonato.id());

        assertTrue(ocupados().isEmpty());
    }
}

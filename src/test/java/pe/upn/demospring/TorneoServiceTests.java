package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.EquipoResponse;
import pe.upn.demospring.dto.GolRequest;
import pe.upn.demospring.dto.GoleadorResponse;
import pe.upn.demospring.dto.JugadorRequest;
import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.PosicionesResponse;
import pe.upn.demospring.dto.ResultadoRequest;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.EquipoService;
import pe.upn.demospring.service.TorneoService;

/** Pruebas del flujo completo de un campeonato. Corren sobre H2. */
@SpringBootTest
@Transactional
class TorneoServiceTests {

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    TorneoService torneoService;

    private CampeonatoResponse campeonatoConEquipos(int cantidad) {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa " + cantidad, LocalDate.now(), null, 500.0, null));
        for (int i = 1; i <= cantidad; i++) {
            equipoService.inscribirEquipo(c.id(), new EquipoRequest("Equipo " + i, "Delegado " + i, "999000" + i,
                    List.of(new JugadorRequest("Goleador " + i, 9), new JugadorRequest("Arquero " + i, 1))));
        }
        return c;
    }

    /** Juega todos los partidos pendientes de la fase indicada: gana el local 2-0 con 2 goles de su n.º 9. */
    private void jugarPendientes(Long idCampeonato, String fase) {
        List<EquipoResponse> equipos = equipoService.listarEquipos(idCampeonato, true);
        for (PartidoResponse p : torneoService.listarPartidos(idCampeonato)) {
            if (p.fase().equals(fase) && p.estado().equals("PENDIENTE")) {
                Long goleador = equipos.stream().filter(e -> e.id().equals(p.idLocal())).findFirst().orElseThrow()
                        .jugadores().stream().filter(j -> j.numeroCamiseta() == 9).findFirst().orElseThrow().id();
                torneoService.registrarResultado(p.id(),
                        new ResultadoRequest(2, 0, null, null, List.of(new GolRequest(goleador, 2))));
            }
        }
    }

    @Test
    void campeonatoNuevoEmpiezaEnInscripciones() {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Verano", LocalDate.now(), null, null, null));
        assertEquals("INSCRIPCIONES", c.estado());
        assertNull(c.campeon());
    }

    @Test
    void fixtureCreaGruposYPartidosSegunCantidadDeEquipos() {
        int[][] casos = { { 8, 2, 12 }, { 10, 2, 20 }, { 12, 4, 12 }, { 14, 4, 18 }, { 16, 4, 24 } };
        for (int[] caso : casos) {
            CampeonatoResponse c = campeonatoConEquipos(caso[0]);
            List<PartidoResponse> fixture = torneoService.generarFixture(c.id());
            assertEquals(caso[2], fixture.size(), caso[0] + " equipos");
            assertEquals(caso[1], torneoService.posiciones(c.id()).size(), caso[0] + " equipos: grupos");
            assertEquals("EN_CURSO", campeonatoService.obtenerCampeonatoPorId(c.id()).estado());
        }
    }

    @Test
    void rechazaCantidadDeEquiposNoValida() {
        CampeonatoResponse c = campeonatoConEquipos(9);
        assertThrows(IllegalStateException.class, () -> torneoService.generarFixture(c.id()));
    }

    @Test
    void cierraInscripcionesYRechazaNombresRepetidos() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        assertThrows(IllegalStateException.class,
                () -> equipoService.inscribirEquipo(c.id(), new EquipoRequest("equipo 1", null, null, null)));
        torneoService.generarFixture(c.id());
        assertThrows(IllegalStateException.class,
                () -> equipoService.inscribirEquipo(c.id(), new EquipoRequest("Equipo Tarde", null, null, null)));
    }

    @Test
    void ocultaTelefonoDelDelegadoAlPublico() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        assertNull(equipoService.listarEquipos(c.id(), false).get(0).telefono());
        assertNotNull(equipoService.listarEquipos(c.id(), true).get(0).telefono());
    }

    @Test
    void noGeneraLlavesConPartidosPendientes() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        torneoService.generarFixture(c.id());
        assertThrows(IllegalStateException.class, () -> torneoService.generarLlaves(c.id()));
    }

    @Test
    void validaPenalesYGoleadores() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        PartidoResponse p = torneoService.generarFixture(c.id()).get(0);
        assertThrows(IllegalArgumentException.class,
                () -> torneoService.registrarResultado(p.id(), new ResultadoRequest(1, 1, 4, 3, null)));

        Long jugadorAjeno = equipoService.listarEquipos(c.id(), true).stream()
                .filter(e -> !e.id().equals(p.idLocal()) && !e.id().equals(p.idVisitante()))
                .findFirst().orElseThrow().jugadores().get(0).id();
        assertThrows(IllegalArgumentException.class, () -> torneoService.registrarResultado(p.id(),
                new ResultadoRequest(1, 0, null, null, List.of(new GolRequest(jugadorAjeno, 1)))));
    }

    @Test
    void tablaDePosicionesSumaPuntosCorrectamente() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        torneoService.generarFixture(c.id());
        jugarPendientes(c.id(), "GRUPOS");
        for (PosicionesResponse g : torneoService.posiciones(c.id())) {
            assertEquals(4, g.filas().size());
            // 6 partidos por grupo, sin empates: 6 victorias x 3 puntos
            assertEquals(18, g.filas().stream().mapToInt(PosicionesResponse.Fila::pts).sum());
            assertTrue(g.filas().get(0).pts() >= g.filas().get(1).pts());
            assertTrue(g.filas().get(0).clasificado() && g.filas().get(1).clasificado());
            assertTrue(!g.filas().get(2).clasificado());
        }
    }

    @Test
    void torneoCompletoHastaElCampeon() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        torneoService.generarFixture(c.id());
        jugarPendientes(c.id(), "GRUPOS");

        List<PosicionesResponse> posiciones = torneoService.posiciones(c.id());
        List<PartidoResponse> semis = torneoService.generarLlaves(c.id());
        assertEquals(2, semis.size());
        assertEquals("SEMIFINAL", semis.get(0).fase());
        // Llave 1: 1.º del grupo A vs 2.º del grupo B
        assertEquals(posiciones.get(0).filas().get(0).idEquipo(), semis.get(0).idLocal());
        assertEquals(posiciones.get(1).filas().get(1).idEquipo(), semis.get(0).idVisitante());

        // Semifinal 1 empatada: se define por penales
        assertThrows(IllegalArgumentException.class, () -> torneoService.registrarResultado(semis.get(0).id(),
                new ResultadoRequest(1, 1, null, null, null)));
        PartidoResponse semi1 = torneoService.registrarResultado(semis.get(0).id(),
                new ResultadoRequest(1, 1, 3, 4, null));
        assertEquals(semi1.idVisitante(), semi1.idGanador());
        jugarPendientes(c.id(), "SEMIFINAL");

        // La final se crea sola con los dos ganadores
        List<PartidoResponse> finales = new ArrayList<>(torneoService.listarPartidos(c.id()).stream()
                .filter(p -> p.fase().equals("FINAL")).toList());
        assertEquals(1, finales.size());
        assertEquals(semi1.idGanador(), finales.get(0).idLocal());

        jugarPendientes(c.id(), "FINAL");
        CampeonatoResponse terminado = campeonatoService.obtenerCampeonatoPorId(c.id());
        assertEquals("FINALIZADO", terminado.estado());
        assertEquals(finales.get(0).local(), terminado.campeon());
        assertEquals(15, torneoService.listarPartidos(c.id()).size());

        List<GoleadorResponse> goleadores = torneoService.goleadores(c.id());
        assertTrue(goleadores.get(0).goles() >= goleadores.get(goleadores.size() - 1).goles());
        assertEquals(1, goleadores.get(0).posicion());
    }

    @Test
    void eliminarCampeonatoBorraTodoLoRelacionado() {
        CampeonatoResponse c = campeonatoConEquipos(8);
        torneoService.generarFixture(c.id());
        jugarPendientes(c.id(), "GRUPOS");
        campeonatoService.eliminarCampeonato(c.id());
        assertThrows(RuntimeException.class, () -> campeonatoService.obtenerCampeonatoPorId(c.id()));
    }
}

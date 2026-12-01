package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.Filter;
import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.InscripcionRequest;
import pe.upn.demospring.dto.JugadorRequest;
import pe.upn.demospring.dto.SolicitudInscripcionResponse;
import pe.upn.demospring.security.AuthService;
import pe.upn.demospring.security.DatosGoogle;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.EquipoService;
import pe.upn.demospring.service.InscripcionService;

/** Inscripcion en linea de equipos (modo DIRECTA y con APROBACION del administrador). Corren sobre H2. */
@SpringBootTest
@Transactional
class InscripcionTests {

    private static final LocalDate INICIO = LocalDate.now().plusDays(20);

    @Autowired
    InscripcionService inscripcionService;

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    EquipoService equipoService;

    @Autowired
    AuthService authService;

    @Autowired
    WebApplicationContext contexto;

    private CampeonatoResponse campeonato(String modo) {
        return campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa " + modo, INICIO, INICIO.plusDays(30), 300.0, null, modo));
    }

    private void cliente(String email) {
        authService.ingresarConGoogle(new DatosGoogle(email, "Delegado " + email, null));
    }

    private InscripcionRequest pedido(Long idCampeonato, String equipo) {
        return new InscripcionRequest(idCampeonato, equipo, "987654321",
                List.of(new JugadorRequest("Juan", 10), new JugadorRequest("Pedro", 9)));
    }

    @Test
    void porDefectoElModoEsConAprobacion() {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Clasica", INICIO, null, null, null));
        assertEquals("APROBACION", c.modoInscripcion());
    }

    @Test
    void modoDirectaInscribeAlEquipoAlInstante() {
        CampeonatoResponse c = campeonato("DIRECTA");
        cliente("ana@gmail.com");

        SolicitudInscripcionResponse s = inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones"));

        assertEquals("APROBADA", s.estado());
        assertNotNull(s.idEquipo());
        assertEquals("Delegado ana@gmail.com", s.delegado());
        assertEquals(2, equipoService.listarEquipos(c.id(), true).get(0).jugadores().size());
    }

    @Test
    void modoAprobacionEsperaAlAdministrador() {
        CampeonatoResponse c = campeonato("APROBACION");
        cliente("ana@gmail.com");
        cliente("luis@gmail.com");

        SolicitudInscripcionResponse pendiente = inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones"));
        assertEquals("PENDIENTE", pendiente.estado());
        assertNull(pendiente.idEquipo());
        assertEquals(0, equipoService.listarEquipos(c.id(), true).size(), "Todavia no entra al torneo");

        // Otro cliente no puede usar el mismo nombre mientras la solicitud espera
        assertThrows(IllegalStateException.class,
                () -> inscripcionService.inscribir("luis@gmail.com", pedido(c.id(), "los halcones")));

        SolicitudInscripcionResponse aprobada = inscripcionService.aprobar(pendiente.id());
        assertEquals("APROBADA", aprobada.estado());
        assertEquals(1, equipoService.listarEquipos(c.id(), true).size());
        assertThrows(IllegalStateException.class, () -> inscripcionService.aprobar(pendiente.id()));
    }

    @Test
    void rechazarYRetirar() {
        CampeonatoResponse c = campeonato("APROBACION");
        cliente("ana@gmail.com");

        SolicitudInscripcionResponse s = inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones"));
        SolicitudInscripcionResponse rechazada = inscripcionService.rechazar(s.id(), "Faltan datos de los jugadores");
        assertEquals("RECHAZADA", rechazada.estado());
        assertEquals("Faltan datos de los jugadores", rechazada.motivoRechazo());

        // Rechazada: puede volver a intentarlo y luego retirar su nueva solicitud
        SolicitudInscripcionResponse otra = inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones"));
        assertEquals("RETIRADA", inscripcionService.retirar("ana@gmail.com", otra.id()).estado());
        assertEquals(2, inscripcionService.misInscripciones("ana@gmail.com").size());
    }

    @Test
    void unaCuentaSoloInscribeUnEquipoPorCampeonato() {
        CampeonatoResponse c = campeonato("DIRECTA");
        cliente("ana@gmail.com");
        inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones"));

        assertThrows(IllegalStateException.class,
                () -> inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Otro Equipo")));
    }

    @Test
    void conLasInscripcionesCerradasNoSePuede() {
        CampeonatoResponse c = campeonato("DIRECTA");
        campeonatoService.cambiarEstado(c.id(), "CANCELADO");
        cliente("ana@gmail.com");

        assertThrows(IllegalStateException.class,
                () -> inscripcionService.inscribir("ana@gmail.com", pedido(c.id(), "Los Halcones")));
    }

    @Test
    void clienteVeSusInscripcionesPeroNoLasSolicitudesDelAdmin() throws Exception {
        String token = authService.ingresarConGoogle(new DatosGoogle("ana@gmail.com", "Ana", null)).token();
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class))
                .build();

        assertEquals(200, estado(mvc, get("/api/mis-inscripciones"), token));
        assertEquals(403, estado(mvc, get("/api/solicitudes-inscripcion").param("idCampeonato", "1"), token));
        assertEquals(401, estado(mvc, get("/api/mis-inscripciones"), null));
    }

    private static int estado(MockMvc mvc, MockHttpServletRequestBuilder peticion, String token) throws Exception {
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(peticion).andReturn().getResponse().getStatus();
    }
}
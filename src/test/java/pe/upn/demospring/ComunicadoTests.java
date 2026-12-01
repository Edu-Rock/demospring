package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import jakarta.servlet.Filter;
import pe.upn.demospring.dto.CampeonatoRequest;
import pe.upn.demospring.dto.CampeonatoResponse;
import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.dto.ComunicadoRequest;
import pe.upn.demospring.dto.ComunicadoResponse;
import pe.upn.demospring.evento.CampeonDeclaradoEvento;
import pe.upn.demospring.service.CampeonatoService;
import pe.upn.demospring.service.CanchaService;
import pe.upn.demospring.service.ComunicadoService;

/** Comunicados (fase 7): los del administrador y los avisos automaticos por eventos. Corren sobre H2. */
@SpringBootTest
@Transactional
class ComunicadoTests {

    private static final LocalDate HOY = LocalDate.now(java.time.ZoneId.of("America/Lima"));

    @Autowired
    ComunicadoService comunicadoService;

    @Autowired
    CampeonatoService campeonatoService;

    @Autowired
    CanchaService canchaService;

    @Autowired
    ApplicationEventPublisher eventos;

    @Autowired
    WebApplicationContext contexto;

    private ComunicadoResponse crear(String titulo, boolean fijado, LocalDate venceEl) {
        return comunicadoService.crear(new ComunicadoRequest(titulo, "Contenido de " + titulo, null, fijado, venceEl, null));
    }

    private List<String> titulosVigentes() {
        return comunicadoService.vigentes().stream().map(ComunicadoResponse::titulo).toList();
    }

    @Test
    void portadaMuestraFijadosPrimeroYOcultaLosVencidos() {
        ComunicadoResponse normal = crear("Horario de feriado", false, null);
        crear("Promo de diciembre", true, HOY.plusDays(10));
        comunicadoService.fijar(normal.id(), false);

        List<String> titulos = titulosVigentes();
        assertEquals("Promo de diciembre", titulos.get(0), "El fijado va primero");
        assertTrue(titulos.contains("Horario de feriado"));
        assertEquals("AVISO", normal.tipo());
    }

    @Test
    void validaVencimientoYTipo() {
        assertThrows(IllegalArgumentException.class, () -> crear("Viejo", false, HOY.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> comunicadoService.crear(
                new ComunicadoRequest("X", "Y", "NOTICIA", false, null, null)));
    }

    @Test
    void crearCampeonatoPublicaUnAvisoAutomatico() {
        CampeonatoResponse c = campeonatoService.crearCampeonato(
                new CampeonatoRequest("Copa Verano", HOY.plusDays(20), HOY.plusDays(40), 500.0, null));

        ComunicadoResponse aviso = comunicadoService.vigentes().stream()
                .filter(x -> x.titulo().equals("Inscripciones abiertas: Copa Verano"))
                .findFirst().orElseThrow();
        assertTrue(aviso.automatico());
        assertEquals("TORNEO", aviso.tipo());
        assertEquals("/campeonatos/" + c.id(), aviso.enlace());
        assertTrue(aviso.contenido().contains("S/ 500.00"));
    }

    @Test
    void canchaEnMantenimientoAvisaYAlVolverReemplazaElAviso() {
        CanchaResponse cancha = canchaService.crearCancha(new CanchaRequest("La Bombonera", "SINTETICO", 70.0, null));

        canchaService.cambiarEstado(cancha.id(), "MANTENIMIENTO");
        assertTrue(titulosVigentes().contains("La Bombonera en mantenimiento"));

        canchaService.cambiarEstado(cancha.id(), "DISPONIBLE");
        List<String> titulos = titulosVigentes();
        assertFalse(titulos.contains("La Bombonera en mantenimiento"), "El aviso viejo se vence");
        assertTrue(titulos.contains("La Bombonera vuelve a estar disponible"));
    }

    @Test
    void elCampeonQuedaFijadoEnLaPortada() {
        eventos.publishEvent(new CampeonDeclaradoEvento(99L, "Copa Primavera", "Los Halcones FC"));

        ComunicadoResponse primero = comunicadoService.vigentes().get(0);
        assertTrue(primero.fijado());
        assertTrue(primero.titulo().contains("Los Halcones FC es campeón de Copa Primavera"));
        assertEquals(HOY.plusDays(15), primero.venceEl());
    }

    @Test
    void laPortadaEsPublicaPeroPublicarRequiereAdmin() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class))
                .build();
        assertEquals(200, mvc.perform(get("/api/comunicados")).andReturn().getResponse().getStatus());
        assertEquals(401, mvc.perform(get("/api/comunicados/todos")).andReturn().getResponse().getStatus());
        assertEquals(401, mvc.perform(post("/api/comunicados")).andReturn().getResponse().getStatus());
    }
}
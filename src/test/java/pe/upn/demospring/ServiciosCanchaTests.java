package pe.upn.demospring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.CanchaRequest;
import pe.upn.demospring.dto.CanchaResponse;
import pe.upn.demospring.service.CanchaService;

/** Servicios de la cancha (banos, vestuarios, estacionamiento, iluminacion, quiosco, techada). */
@SpringBootTest
@Transactional
class ServiciosCanchaTests {

    @Autowired
    CanchaService canchaService;

    private CanchaRequest conServicios(String nombre, List<String> servicios) {
        return new CanchaRequest(nombre, "SINTETICO", 80.0, null, null, "futbol 7", null, null, servicios);
    }

    @Test
    void guardaLosServiciosSinRepetirYEnOrdenFijo() {
        CanchaResponse c = canchaService.crearCancha(
                conServicios("Cancha Full", List.of("iluminacion", "Baños", "techada", "BANOS")));

        assertEquals(List.of("BANOS", "ILUMINACION", "TECHADA"), c.servicios());
    }

    @Test
    void alEditarSeReemplazanLosServicios() {
        CanchaResponse c = canchaService.crearCancha(conServicios("Cancha Edit", List.of("BANOS", "QUIOSCO")));
        CanchaResponse editada = canchaService.actualizarCancha(c.id(),
                conServicios("Cancha Edit", List.of("ESTACIONAMIENTO")));

        assertEquals(List.of("ESTACIONAMIENTO"), editada.servicios());
        assertTrue(canchaService.actualizarCancha(c.id(), conServicios("Cancha Edit", List.of())).servicios().isEmpty());
    }

    @Test
    void sinServiciosDevuelveListaVacia() {
        CanchaResponse c = canchaService.crearCancha(new CanchaRequest("Cancha Simple", "NATURAL", 60.0, null));
        assertTrue(c.servicios().isEmpty());
    }

    @Test
    void servicioInvalidoDa400() {
        assertThrows(IllegalArgumentException.class,
                () -> canchaService.crearCancha(conServicios("Cancha X", List.of("PISCINA"))));
    }
}

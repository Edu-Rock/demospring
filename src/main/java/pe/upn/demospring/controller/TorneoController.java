package pe.upn.demospring.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.EquipoResponse;
import pe.upn.demospring.dto.GoleadorResponse;
import pe.upn.demospring.dto.JugadorRequest;
import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.PosicionesResponse;
import pe.upn.demospring.dto.ResultadoRequest;
import pe.upn.demospring.service.EquipoService;
import pe.upn.demospring.service.TorneoService;

/**
 * Gestión del torneo: equipos, fixture, llaves, resultados, posiciones y goleadores.
 * Los GET bajo /api/campeonatos/** son públicos (SecurityConfig); el resto requiere JWT.
 */
@RestController
@RequestMapping("/api")
@Tag(name = "Torneo")
public class TorneoController {
    private final EquipoService equipoService;
    private final TorneoService torneoService;

    public TorneoController(EquipoService equipoService, TorneoService torneoService) {
        this.equipoService = equipoService;
        this.torneoService = torneoService;
    }

    // ---------------- Equipos ----------------

    @GetMapping("/campeonatos/{idCampeonato}/equipos")
    @Operation(summary = "Equipos inscritos (el telefono del delegado solo lo ve el ADMIN)")
    public List<EquipoResponse> listarEquipos(@PathVariable Long idCampeonato, Authentication auth) {
        return equipoService.listarEquipos(idCampeonato, esAdmin(auth));
    }

    /**
     * Desde la fase 5 tambien inician sesion los CLIENTES (Gmail): tener sesion ya no significa ser administrador.
     * El telefono de los delegados es un dato personal: solo se incluye con el rol ADMIN.
     */
    static boolean esAdmin(Authentication auth) {
        return auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    @PostMapping("/campeonatos/{idCampeonato}/equipos")
    @Operation(summary = "Inscribir un equipo con su plantel")
    public ResponseEntity<EquipoResponse> inscribirEquipo(@PathVariable Long idCampeonato,
            @Valid @RequestBody EquipoRequest solicitud) {
        EquipoResponse creado = equipoService.inscribirEquipo(idCampeonato, solicitud);
        return ResponseEntity.created(URI.create("/api/equipos/" + creado.id())).body(creado);
    }

    @PutMapping("/equipos/{idEquipo}")
    @Operation(summary = "Editar equipo y reemplazar su plantel (solo en INSCRIPCIONES)")
    public EquipoResponse actualizarEquipo(@PathVariable Long idEquipo, @Valid @RequestBody EquipoRequest solicitud) {
        return equipoService.actualizarEquipo(idEquipo, solicitud);
    }

    @DeleteMapping("/equipos/{idEquipo}")
    @Operation(summary = "Retirar un equipo (solo en INSCRIPCIONES)")
    public ResponseEntity<Void> eliminarEquipo(@PathVariable Long idEquipo) {
        equipoService.eliminarEquipo(idEquipo);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/equipos/{idEquipo}/jugadores")
    @Operation(summary = "Agregar un jugador al plantel")
    public ResponseEntity<EquipoResponse> agregarJugador(@PathVariable Long idEquipo,
            @Valid @RequestBody JugadorRequest solicitud) {
        return ResponseEntity.status(HttpStatus.CREATED).body(equipoService.agregarJugador(idEquipo, solicitud));
    }

    // ---------------- Fixture y llaves ----------------

    @PostMapping("/campeonatos/{idCampeonato}/fixture")
    @Operation(summary = "Sortear grupos y generar los partidos de la fase de grupos (cierra inscripciones)")
    public ResponseEntity<List<PartidoResponse>> generarFixture(@PathVariable Long idCampeonato) {
        return ResponseEntity.status(HttpStatus.CREATED).body(torneoService.generarFixture(idCampeonato));
    }

    @PostMapping("/campeonatos/{idCampeonato}/llaves")
    @Operation(summary = "Generar la primera ronda eliminatoria con los 2 primeros de cada grupo")
    public ResponseEntity<List<PartidoResponse>> generarLlaves(@PathVariable Long idCampeonato) {
        return ResponseEntity.status(HttpStatus.CREATED).body(torneoService.generarLlaves(idCampeonato));
    }

    // ---------------- Partidos y resultados ----------------

    @GetMapping("/campeonatos/{idCampeonato}/partidos")
    @Operation(summary = "Todos los partidos del campeonato (grupos y eliminatorias)")
    public List<PartidoResponse> listarPartidos(@PathVariable Long idCampeonato) {
        return torneoService.listarPartidos(idCampeonato);
    }

    @PutMapping("/partidos/{idPartido}/resultado")
    @Operation(summary = "Registrar o corregir el resultado y los goleadores de un partido")
    public PartidoResponse registrarResultado(@PathVariable Long idPartido,
            @Valid @RequestBody ResultadoRequest solicitud) {
        return torneoService.registrarResultado(idPartido, solicitud);
    }

    // ---------------- Tablas ----------------

    @GetMapping("/campeonatos/{idCampeonato}/posiciones")
    @Operation(summary = "Tabla de posiciones por grupo")
    public List<PosicionesResponse> posiciones(@PathVariable Long idCampeonato) {
        return torneoService.posiciones(idCampeonato);
    }

    @GetMapping("/campeonatos/{idCampeonato}/goleadores")
    @Operation(summary = "Tabla de goleadores")
    public List<GoleadorResponse> goleadores(@PathVariable Long idCampeonato) {
        return torneoService.goleadores(idCampeonato);
    }
}
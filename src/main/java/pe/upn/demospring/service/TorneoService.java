package pe.upn.demospring.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.GolRequest;
import pe.upn.demospring.dto.GoleadorResponse;
import pe.upn.demospring.dto.PartidoResponse;
import pe.upn.demospring.dto.PosicionesResponse;
import pe.upn.demospring.dto.ResultadoRequest;
import pe.upn.demospring.entity.Campeonato;
import pe.upn.demospring.entity.EstadoCampeonato;
import pe.upn.demospring.entity.Equipo;
import pe.upn.demospring.entity.Gol;
import pe.upn.demospring.entity.Jugador;
import pe.upn.demospring.entity.Partido;
import pe.upn.demospring.evento.CampeonDeclaradoEvento;
import pe.upn.demospring.evento.FixtureGeneradoEvento;
import pe.upn.demospring.evento.LlavesGeneradasEvento;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CampeonatoRepository;
import pe.upn.demospring.repository.EquipoRepository;
import pe.upn.demospring.repository.GolRepository;
import pe.upn.demospring.repository.JugadorRepository;
import pe.upn.demospring.repository.PartidoRepository;
import pe.upn.demospring.torneo.Fase;
import pe.upn.demospring.torneo.ReglasTorneo;
import pe.upn.demospring.torneo.ReglasTorneo.Cruce;
import pe.upn.demospring.torneo.TablaPosiciones;

/**
 * Lógica del campeonato: fixture de grupos, llaves eliminatorias, resultados,
 * tabla de posiciones y goleadores. Todo se calcula en el backend.
 */
@Service
@Transactional
public class TorneoService {
    private static final int CLASIFICAN_POR_GRUPO = 2;

    private final CampeonatoRepository campeonatoRepository;
    private final EquipoRepository equipoRepository;
    private final PartidoRepository partidoRepository;
    private final JugadorRepository jugadorRepository;
    private final GolRepository golRepository;
    private final ApplicationEventPublisher eventos;
    private final Random azar = new Random();

    public TorneoService(CampeonatoRepository campeonatoRepository, EquipoRepository equipoRepository,
            PartidoRepository partidoRepository, JugadorRepository jugadorRepository, GolRepository golRepository,
            ApplicationEventPublisher eventos) {
        this.campeonatoRepository = campeonatoRepository;
        this.equipoRepository = equipoRepository;
        this.partidoRepository = partidoRepository;
        this.jugadorRepository = jugadorRepository;
        this.golRepository = golRepository;
        this.eventos = eventos;
    }

    // ------------------------------------------------------------------
    // Fixture de grupos
    // ------------------------------------------------------------------

    /**
     * Sortea los grupos y crea todos los partidos de la fase de grupos (todos contra todos).
     * Cierra las inscripciones: el campeonato pasa a EN_CURSO.
     */
    public List<PartidoResponse> generarFixture(Long idCampeonato) {
        Campeonato campeonato = buscarCampeonato(idCampeonato);
        if (!EstadoCampeonato.INSCRIPCIONES.name().equals(campeonato.getEstado())) {
            throw new IllegalStateException("Solo se puede generar el fixture con el campeonato en INSCRIPCIONES (estado: "
                    + campeonato.getEstado() + ")");
        }
        if (partidoRepository.existsByCampeonatoId(idCampeonato)) {
            throw new IllegalStateException("El fixture de este campeonato ya fue generado");
        }

        List<Equipo> equipos = new ArrayList<>(equipoRepository.findByCampeonatoIdOrderByNombreAsc(idCampeonato));
        int[] tamanios = ReglasTorneo.tamaniosDeGrupo(equipos.size()); // valida 8/10/12/14/16
        Collections.shuffle(equipos, azar);

        List<Partido> partidos = new ArrayList<>();
        int desde = 0;
        for (int g = 0; g < tamanios.length; g++) {
            String grupo = ReglasTorneo.letraGrupo(g);
            List<Equipo> delGrupo = equipos.subList(desde, desde + tamanios[g]);
            delGrupo.forEach(e -> e.asignarGrupo(grupo));
            desde += tamanios[g];

            List<List<int[]>> jornadas = ReglasTorneo.todosContraTodos(delGrupo.size());
            for (int j = 0; j < jornadas.size(); j++) {
                for (int[] par : jornadas.get(j)) {
                    partidos.add(Partido.deGrupo(campeonato, grupo, j + 1, delGrupo.get(par[0]), delGrupo.get(par[1])));
                }
            }
        }

        campeonato.cambiarEstado(EstadoCampeonato.EN_CURSO.name());
        List<PartidoResponse> fixture = ordenar(partidoRepository.saveAll(partidos)).stream()
                .map(PartidoResponse::de).toList();
        eventos.publishEvent(new FixtureGeneradoEvento(campeonato.getId(), campeonato.getNombre(), equipos.size(),
                partidos.size(), campeonato.getFechaFin()));
        return fixture;
    }

    // ------------------------------------------------------------------
    // Llaves eliminatorias
    // ------------------------------------------------------------------

    /** Con todos los partidos de grupos jugados, crea la primera ronda eliminatoria con los 2 primeros de cada grupo. */
    public List<PartidoResponse> generarLlaves(Long idCampeonato) {
        Campeonato campeonato = buscarCampeonato(idCampeonato);
        validarEnCurso(campeonato);
        List<Partido> deGrupos = partidoRepository.findByCampeonatoId(idCampeonato).stream()
                .filter(p -> p.getFase() == Fase.GRUPOS)
                .toList();
        if (deGrupos.isEmpty()) {
            throw new IllegalStateException("Primero hay que generar el fixture de grupos");
        }
        if (partidoRepository.existsByCampeonatoIdAndFaseNot(idCampeonato, Fase.GRUPOS)) {
            throw new IllegalStateException("Las llaves de este campeonato ya fueron generadas");
        }
        long pendientes = deGrupos.stream().filter(p -> !p.jugado()).count();
        if (pendientes > 0) {
            throw new IllegalStateException("Faltan " + pendientes + " partidos de la fase de grupos por jugar");
        }

        Map<String, List<TablaPosiciones.Fila>> tablas = tablasPorGrupo(idCampeonato, deGrupos);
        Map<Long, Equipo> equiposPorId = equipoRepository.findByCampeonatoIdOrderByNombreAsc(idCampeonato).stream()
                .collect(Collectors.toMap(Equipo::getId, Function.identity()));

        Fase fase = ReglasTorneo.faseInicialEliminatoria(tablas.size());
        List<Cruce> cruces = ReglasTorneo.crucesIniciales(tablas.size());
        List<Partido> llaves = new ArrayList<>();
        for (int i = 0; i < cruces.size(); i++) {
            Cruce c = cruces.get(i);
            Equipo local = equiposPorId.get(tablas.get(c.grupoLocal()).get(c.posicionLocal() - 1).getIdEquipo());
            Equipo visitante = equiposPorId.get(tablas.get(c.grupoVisitante()).get(c.posicionVisitante() - 1).getIdEquipo());
            llaves.add(Partido.deEliminatoria(campeonato, fase, i + 1, local, visitante));
        }
        List<PartidoResponse> creadas = partidoRepository.saveAll(llaves).stream().map(PartidoResponse::de).toList();
        eventos.publishEvent(new LlavesGeneradasEvento(campeonato.getId(), campeonato.getNombre(), fase.name(),
                campeonato.getFechaFin()));
        return creadas;
    }

    // ------------------------------------------------------------------
    // Resultados
    // ------------------------------------------------------------------

    /**
     * Registra (o corrige) el resultado de un partido y sus goleadores.
     * En eliminatorias, cuando se completa una ronda se crea la siguiente automáticamente;
     * al registrar la final se declara al campeón.
     */
    public PartidoResponse registrarResultado(Long idPartido, ResultadoRequest solicitud) {
        Partido partido = partidoRepository.findById(idPartido)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el partido con id " + idPartido));
        Campeonato campeonato = partido.getCampeonato();
        Long idCampeonato = campeonato.getId();
        validarEnCurso(campeonato);
        validarQueSePuedeEditar(partido, idCampeonato);

        int gl = solicitud.golesLocal();
        int gv = solicitud.golesVisitante();
        Integer pl = solicitud.penalesLocal();
        Integer pv = solicitud.penalesVisitante();
        validarPenales(partido.getFase(), gl, gv, pl, pv);

        List<Gol> goles = construirGoles(partido, solicitud.goles(), gl, gv);
        partido.registrarResultado(gl, gv, pl, pv);
        partido.reemplazarGoles(goles);
        partidoRepository.save(partido);

        if (partido.getFase().esEliminatoria()) {
            avanzarEliminatoria(campeonato, partido.getFase());
        }
        return PartidoResponse.de(partido);
    }

    private void validarQueSePuedeEditar(Partido partido, Long idCampeonato) {
        if (partido.getFase() == Fase.GRUPOS) {
            if (partidoRepository.existsByCampeonatoIdAndFaseNot(idCampeonato, Fase.GRUPOS)) {
                throw new IllegalStateException("La fase de grupos ya termino: las llaves ya fueron generadas");
            }
            return;
        }
        Fase siguiente = partido.getFase().siguiente();
        if (siguiente != null && partidoRepository.existsByCampeonatoIdAndFase(idCampeonato, siguiente)) {
            throw new IllegalStateException("No se puede modificar: la ronda de " + siguiente + " ya fue generada");
        }
    }

    private static void validarPenales(Fase fase, int gl, int gv, Integer pl, Integer pv) {
        boolean hayPenales = pl != null || pv != null;
        if (fase == Fase.GRUPOS) {
            if (hayPenales) {
                throw new IllegalArgumentException("En la fase de grupos no hay definicion por penales");
            }
            return;
        }
        if (gl != gv) {
            if (hayPenales) {
                throw new IllegalArgumentException("Solo se registran penales cuando el partido termina empatado");
            }
            return;
        }
        if (pl == null || pv == null) {
            throw new IllegalArgumentException("Empate en eliminatoria: hay que registrar el resultado de los penales");
        }
        if (pl.equals(pv)) {
            throw new IllegalArgumentException("Los penales no pueden terminar empatados");
        }
    }

    private List<Gol> construirGoles(Partido partido, List<GolRequest> solicitud, int gl, int gv) {
        List<Gol> goles = new ArrayList<>();
        if (solicitud == null) {
            return goles;
        }
        Long idLocal = partido.getEquipoLocal().getId();
        Long idVisitante = partido.getEquipoVisitante().getId();
        int sumaLocal = 0;
        int sumaVisitante = 0;
        Set<Long> vistos = new HashSet<>();
        for (GolRequest g : solicitud) {
            if (!vistos.add(g.idJugador())) {
                throw new IllegalArgumentException("El jugador " + g.idJugador() + " esta repetido en la lista de goles");
            }
            Jugador jugador = jugadorRepository.findById(g.idJugador())
                    .orElseThrow(() -> new ResourceNotFoundException("No existe el jugador con id " + g.idJugador()));
            Long idEquipo = jugador.getEquipo().getId();
            if (idEquipo.equals(idLocal)) {
                sumaLocal += g.cantidad();
            } else if (idEquipo.equals(idVisitante)) {
                sumaVisitante += g.cantidad();
            } else {
                throw new IllegalArgumentException("El jugador " + jugador.getNombre() + " no juega en este partido");
            }
            goles.add(new Gol(partido, jugador, g.cantidad()));
        }
        if (sumaLocal > gl || sumaVisitante > gv) {
            throw new IllegalArgumentException("La suma de goles de los jugadores no puede superar el marcador");
        }
        return goles;
    }

    /** Si la ronda está completa, crea la siguiente (ganador llave 1 vs llave 2, 3 vs 4) o declara al campeón. */
    private void avanzarEliminatoria(Campeonato campeonato, Fase fase) {
        List<Partido> ronda = partidoRepository.findByCampeonatoIdAndFaseOrderByLlaveAsc(campeonato.getId(), fase);
        if (ronda.stream().anyMatch(p -> !p.jugado())) {
            return;
        }
        if (fase == Fase.FINAL) {
            String campeon = ronda.get(0).ganador().getNombre();
            campeonato.declararCampeon(campeon);
            eventos.publishEvent(new CampeonDeclaradoEvento(campeonato.getId(), campeonato.getNombre(), campeon));
            return;
        }
        Fase siguiente = fase.siguiente();
        List<Partido> nuevos = new ArrayList<>();
        for (int i = 0; i + 1 < ronda.size(); i += 2) {
            nuevos.add(Partido.deEliminatoria(campeonato, siguiente, i / 2 + 1,
                    ronda.get(i).ganador(), ronda.get(i + 1).ganador()));
        }
        partidoRepository.saveAll(nuevos);
    }

    // ------------------------------------------------------------------
    // Consultas públicas
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<PartidoResponse> listarPartidos(Long idCampeonato) {
        buscarCampeonato(idCampeonato);
        return ordenar(partidoRepository.findByCampeonatoId(idCampeonato)).stream()
                .map(PartidoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PosicionesResponse> posiciones(Long idCampeonato) {
        buscarCampeonato(idCampeonato);
        List<Partido> deGrupos = partidoRepository.findByCampeonatoId(idCampeonato).stream()
                .filter(p -> p.getFase() == Fase.GRUPOS)
                .toList();
        List<PosicionesResponse> respuesta = new ArrayList<>();
        tablasPorGrupo(idCampeonato, deGrupos).forEach((grupo, filas) -> {
            List<PosicionesResponse.Fila> lista = new ArrayList<>();
            for (int i = 0; i < filas.size(); i++) {
                TablaPosiciones.Fila f = filas.get(i);
                lista.add(new PosicionesResponse.Fila(i + 1, f.getIdEquipo(), f.getEquipo(), f.getPj(), f.getPg(),
                        f.getPe(), f.getPp(), f.getGf(), f.getGc(), f.getDg(), f.getPts(), i < CLASIFICAN_POR_GRUPO));
            }
            respuesta.add(new PosicionesResponse(grupo, lista));
        });
        return respuesta;
    }

    /** Tabla de goleadores. Jugadores con los mismos goles comparten posición. */
    @Transactional(readOnly = true)
    public List<GoleadorResponse> goleadores(Long idCampeonato) {
        buscarCampeonato(idCampeonato);
        List<GolRepository.GoleadorFila> filas = golRepository.goleadores(idCampeonato);
        List<GoleadorResponse> respuesta = new ArrayList<>();
        int posicion = 0;
        long golesAnterior = -1;
        for (int i = 0; i < filas.size(); i++) {
            GolRepository.GoleadorFila f = filas.get(i);
            if (f.getGoles() != golesAnterior) {
                posicion = i + 1;
                golesAnterior = f.getGoles();
            }
            respuesta.add(new GoleadorResponse(posicion, f.getIdJugador(), f.getJugador(), f.getEquipo(), f.getGoles()));
        }
        return respuesta;
    }

    // ------------------------------------------------------------------
    // Auxiliares
    // ------------------------------------------------------------------

    /** Tabla de cada grupo (A, B, C...) calculada con los partidos de grupos ya jugados. */
    private Map<String, List<TablaPosiciones.Fila>> tablasPorGrupo(Long idCampeonato, List<Partido> deGrupos) {
        Map<String, List<TablaPosiciones.EquipoRef>> equiposPorGrupo = new TreeMap<>();
        for (Equipo e : equipoRepository.findByCampeonatoIdOrderByNombreAsc(idCampeonato)) {
            if (e.getGrupo() != null) {
                equiposPorGrupo.computeIfAbsent(e.getGrupo(), g -> new ArrayList<>())
                        .add(new TablaPosiciones.EquipoRef(e.getId(), e.getNombre()));
            }
        }
        List<TablaPosiciones.Resultado> resultados = deGrupos.stream()
                .filter(Partido::jugado)
                .map(p -> new TablaPosiciones.Resultado(p.getEquipoLocal().getId(), p.getEquipoVisitante().getId(),
                        p.getGolesLocal(), p.getGolesVisitante()))
                .toList();

        Map<String, List<TablaPosiciones.Fila>> tablas = new TreeMap<>();
        equiposPorGrupo.forEach((grupo, equipos) -> tablas.put(grupo, TablaPosiciones.calcular(equipos, resultados)));
        return tablas;
    }

    /** Orden de presentación: fase, grupo, jornada, llave. */
    private static List<Partido> ordenar(List<Partido> partidos) {
        List<Partido> copia = new ArrayList<>(partidos);
        copia.sort(Comparator.comparing(Partido::getFase)
                .thenComparing(p -> p.getGrupo() == null ? "" : p.getGrupo())
                .thenComparing(p -> p.getJornada() == null ? 0 : p.getJornada())
                .thenComparing(p -> p.getLlave() == null ? 0 : p.getLlave())
                .thenComparing(p -> p.getId() == null ? 0L : p.getId()));
        return copia;
    }

    private static void validarEnCurso(Campeonato campeonato) {
        if (!EstadoCampeonato.EN_CURSO.name().equals(campeonato.getEstado())) {
            throw new IllegalStateException("El campeonato no esta EN_CURSO (estado: " + campeonato.getEstado() + ")");
        }
    }

    private Campeonato buscarCampeonato(Long id) {
        return campeonatoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el campeonato con id " + id));
    }
}
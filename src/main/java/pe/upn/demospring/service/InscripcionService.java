package pe.upn.demospring.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.EquipoResponse;
import pe.upn.demospring.dto.InscripcionRequest;
import pe.upn.demospring.dto.JugadorRequest;
import pe.upn.demospring.dto.SolicitudInscripcionResponse;
import pe.upn.demospring.entity.Campeonato;
import pe.upn.demospring.entity.EstadoCampeonato;
import pe.upn.demospring.entity.EstadoSolicitud;
import pe.upn.demospring.entity.JugadorSolicitado;
import pe.upn.demospring.entity.ModoInscripcion;
import pe.upn.demospring.entity.SolicitudInscripcion;
import pe.upn.demospring.entity.Usuario;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CampeonatoRepository;
import pe.upn.demospring.repository.EquipoRepository;
import pe.upn.demospring.repository.SolicitudInscripcionRepository;
import pe.upn.demospring.repository.UsuarioRepository;
import pe.upn.demospring.torneo.ReglasTorneo;

/**
 * Inscripcion en linea de equipos por clientes con cuenta de Google.
 * El modo lo elige el administrador en cada campeonato:
 *  - APROBACION: la solicitud queda PENDIENTE hasta que el administrador la aprueba o la rechaza.
 *  - DIRECTA: se aprueba al instante.
 * Al aprobarse se usa EquipoService.inscribirEquipo: mismas reglas que la inscripcion del administrador
 * (inscripciones abiertas, maximo 16 equipos, nombre unico, camisetas sin repetir).
 */
@Service
@Transactional
public class InscripcionService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");
    private static final Set<EstadoSolicitud> ACTIVAS = Set.of(EstadoSolicitud.PENDIENTE, EstadoSolicitud.APROBADA);

    private final SolicitudInscripcionRepository solicitudRepository;
    private final CampeonatoRepository campeonatoRepository;
    private final EquipoRepository equipoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EquipoService equipoService;

    public InscripcionService(SolicitudInscripcionRepository solicitudRepository,
            CampeonatoRepository campeonatoRepository, EquipoRepository equipoRepository,
            UsuarioRepository usuarioRepository, EquipoService equipoService) {
        this.solicitudRepository = solicitudRepository;
        this.campeonatoRepository = campeonatoRepository;
        this.equipoRepository = equipoRepository;
        this.usuarioRepository = usuarioRepository;
        this.equipoService = equipoService;
    }

    /** POST /api/mis-inscripciones */
    public SolicitudInscripcionResponse inscribir(String email, InscripcionRequest solicitud) {
        Usuario usuario = buscarUsuario(email);
        Campeonato campeonato = campeonatoRepository.findById(solicitud.idCampeonato())
                .orElseThrow(() -> new ResourceNotFoundException("No existe el campeonato con id " + solicitud.idCampeonato()));
        if (!EstadoCampeonato.INSCRIPCIONES.name().equals(campeonato.getEstado())) {
            throw new IllegalStateException("Las inscripciones de " + campeonato.getNombre() + " estan cerradas");
        }
        if (solicitudRepository.existsByCampeonatoIdAndUsuarioIdAndEstadoIn(campeonato.getId(), usuario.getId(), ACTIVAS)) {
            throw new IllegalStateException("Tu cuenta ya tiene un equipo inscrito o una solicitud pendiente en este campeonato");
        }
        if (equipoRepository.countByCampeonatoId(campeonato.getId()) >= ReglasTorneo.MAX_EQUIPOS) {
            throw new IllegalStateException("El campeonato ya tiene el maximo de " + ReglasTorneo.MAX_EQUIPOS + " equipos");
        }
        String nombre = solicitud.nombreEquipo().trim();
        if (equipoRepository.existsByCampeonatoIdAndNombreIgnoreCase(campeonato.getId(), nombre)
                || solicitudRepository.existsByCampeonatoIdAndEstadoAndNombreEquipoIgnoreCase(campeonato.getId(),
                        EstadoSolicitud.PENDIENTE, nombre)) {
            throw new IllegalStateException("Ya existe un equipo llamado '" + nombre + "' en este campeonato");
        }
        List<JugadorRequest> jugadores = solicitud.jugadores() == null ? List.of() : solicitud.jugadores();
        validarCamisetas(jugadores);

        SolicitudInscripcion nueva = solicitudRepository.save(new SolicitudInscripcion(campeonato, usuario, nombre,
                usuario.getNombre(), solicitud.telefono().trim(),
                jugadores.stream().map(j -> new JugadorSolicitado(j.nombre().trim(), j.numeroCamiseta())).toList(),
                ahora()));

        if (campeonato.getModoInscripcion() == ModoInscripcion.DIRECTA) {
            crearEquipo(nueva);
        }
        return SolicitudInscripcionResponse.de(nueva);
    }

    /** GET /api/mis-inscripciones */
    @Transactional(readOnly = true)
    public List<SolicitudInscripcionResponse> misInscripciones(String email) {
        return usuarioRepository.findByEmail(normalizar(email))
                .map(u -> solicitudRepository.findByUsuarioIdOrderByFechaSolicitudDesc(u.getId()).stream()
                        .map(SolicitudInscripcionResponse::de)
                        .toList())
                .orElse(List.of());
    }

    /** PATCH /api/mis-inscripciones/{id}/retirar: solo una solicitud propia PENDIENTE. */
    public SolicitudInscripcionResponse retirar(String email, Long id) {
        Usuario usuario = buscarUsuario(email);
        SolicitudInscripcion solicitud = solicitudRepository.findById(id)
                .filter(s -> s.getUsuario().getId().equals(usuario.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("No tienes una solicitud con id " + id));
        exigirPendiente(solicitud);
        solicitud.retirar(ahora());
        return SolicitudInscripcionResponse.de(solicitud);
    }

    /** GET /api/solicitudes-inscripcion?idCampeonato= (ADMIN) */
    @Transactional(readOnly = true)
    public List<SolicitudInscripcionResponse> solicitudesDe(Long idCampeonato, String estado) {
        List<SolicitudInscripcion> lista = estado == null || estado.isBlank()
                ? solicitudRepository.findByCampeonatoIdOrderByFechaSolicitudDesc(idCampeonato)
                : solicitudRepository.findByCampeonatoIdAndEstadoOrderByFechaSolicitudAsc(idCampeonato,
                        estadoDesde(estado));
        return lista.stream().map(SolicitudInscripcionResponse::de).toList();
    }

    /** PATCH /api/solicitudes-inscripcion/{id}/aprobar (ADMIN): crea el equipo. */
    public SolicitudInscripcionResponse aprobar(Long id) {
        SolicitudInscripcion solicitud = buscar(id);
        exigirPendiente(solicitud);
        crearEquipo(solicitud);
        return SolicitudInscripcionResponse.de(solicitud);
    }

    /** PATCH /api/solicitudes-inscripcion/{id}/rechazar (ADMIN). */
    public SolicitudInscripcionResponse rechazar(Long id, String motivo) {
        SolicitudInscripcion solicitud = buscar(id);
        exigirPendiente(solicitud);
        solicitud.rechazar(motivo == null || motivo.isBlank() ? null : motivo.trim(), ahora());
        return SolicitudInscripcionResponse.de(solicitud);
    }

    private void crearEquipo(SolicitudInscripcion solicitud) {
        EquipoResponse equipo = equipoService.inscribirEquipo(solicitud.getCampeonato().getId(), new EquipoRequest(
                solicitud.getNombreEquipo(), solicitud.getDelegado(), solicitud.getTelefono(),
                solicitud.getJugadores().stream().map(j -> new JugadorRequest(j.getNombre(), j.getNumeroCamiseta())).toList()));
        solicitud.aprobar(equipo.id(), ahora());
    }

    private static void exigirPendiente(SolicitudInscripcion solicitud) {
        if (solicitud.getEstado() != EstadoSolicitud.PENDIENTE) {
            throw new IllegalStateException("La solicitud #" + solicitud.getId() + " ya esta " + solicitud.getEstado());
        }
    }

    private static void validarCamisetas(List<JugadorRequest> jugadores) {
        Set<Integer> numeros = new HashSet<>();
        for (JugadorRequest j : jugadores) {
            if (j.numeroCamiseta() != null && !numeros.add(j.numeroCamiseta())) {
                throw new IllegalArgumentException("El numero de camiseta " + j.numeroCamiseta() + " esta repetido");
            }
        }
    }

    private static EstadoSolicitud estadoDesde(String valor) {
        try {
            return EstadoSolicitud.valueOf(valor.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de solicitud invalido: '" + valor + "'");
        }
    }

    private SolicitudInscripcion buscar(Long id) {
        return solicitudRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la solicitud con id " + id));
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(normalizar(email))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe la cuenta " + email + ". Inicia sesion con Google nuevamente"));
    }

    private static String normalizar(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static LocalDateTime ahora() {
        return LocalDateTime.now(ZONA_PERU);
    }
}
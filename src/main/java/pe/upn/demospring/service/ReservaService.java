package pe.upn.demospring.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Comparator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.DisponibilidadResponse;
import pe.upn.demospring.dto.DisponibilidadResponse.Bloque;
import pe.upn.demospring.dto.DisponibilidadDiaResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.dto.ReservaClienteRequest;
import pe.upn.demospring.dto.ReservaRequest;
import pe.upn.demospring.dto.ReservaResponse;
import pe.upn.demospring.entity.Cancha;
import pe.upn.demospring.entity.EstadoCancha;
import pe.upn.demospring.entity.EstadoReserva;
import pe.upn.demospring.entity.MetodoPago;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.entity.Usuario;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CanchaRepository;
import pe.upn.demospring.repository.ReservaRepository;
import pe.upn.demospring.repository.UsuarioRepository;

@Service
@Transactional
public class ReservaService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");
    private static final String MSG_CRUCE = "El horario seleccionado ya se encuentra reservado para esta cancha";

    private final ReservaRepository reservaRepository;
    private final CanchaRepository canchaRepository;
    private final UsuarioRepository usuarioRepository;
    private final TarifaHoraria tarifa;
    private final LocalTime horaApertura;
    private final LocalTime horaCierre;

    public ReservaService(
            ReservaRepository reservaRepository,
            CanchaRepository canchaRepository,
            UsuarioRepository usuarioRepository,
            TarifaHoraria tarifa,
            @Value("${app.reservas.hora-apertura:08:00}") String horaApertura,
            @Value("${app.reservas.hora-cierre:23:00}") String horaCierre) {
        this.reservaRepository = reservaRepository;
        this.canchaRepository = canchaRepository;
        this.usuarioRepository = usuarioRepository;
        this.tarifa = tarifa;
        this.horaApertura = LocalTime.parse(horaApertura.trim());
        this.horaCierre = LocalTime.parse(horaCierre.trim());
    }

    @Transactional(readOnly = true)
    public PageResponse<ReservaResponse> obtenerReservas(Pageable pageable) {
        return PageResponse.de(reservaRepository.findAll(pageable).map(ReservaResponse::de));
    }

    @Transactional(readOnly = true)
    public ReservaResponse obtenerReservaPorId(Long id) {
        return ReservaResponse.de(buscar(id));
    }

    /**
     * Bloques ocupados y libres (de 1 hora) de una cancha en una fecha,
     * dentro del horario de atencion. Endpoint publico: no expone datos del cliente.
     */
    @Transactional(readOnly = true)
    public DisponibilidadResponse consultarDisponibilidad(Long idCancha, LocalDate fecha) {
        Cancha cancha = canchaRepository.findById(idCancha)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la cancha con id " + idCancha));

        List<Bloque> ocupados = reservaRepository.buscarActivasPorCanchaYFecha(idCancha, fecha).stream()
                .map(ReservaService::bloqueOcupado)
                .toList();

        List<Bloque> libres = new ArrayList<>();
        boolean canchaDisponible = EstadoCancha.DISPONIBLE.name().equalsIgnoreCase(cancha.getEstado());
        if (canchaDisponible) {
            for (LocalTime inicio = horaApertura; inicio.isBefore(horaCierre); inicio = inicio.plusHours(1)) {
                LocalTime fin = inicio.plusHours(1);
                if (!seCruzaConAlguno(inicio, fin, ocupados)) {
                    libres.add(new Bloque(inicio, fin, tarifa.precioDeLaHora(cancha, fecha, inicio)));
                }
            }
        }

        return new DisponibilidadResponse(cancha.getId(), cancha.getNombre(), cancha.getEstado(),
                cancha.getPrecioHora(), fecha, horaApertura, horaCierre, ocupados, libres,
                cancha.getPrecioHoraPunta(), tarifa.getHoraPuntaDesde(), tarifa.puntaTodoElDia(fecha));
    }

    /**
     * Resumen del día de TODAS las canchas (tarjetas de la página de inicio), en dos consultas.
     * Si la fecha es hoy, los bloques que ya empezaron no cuentan como libres.
     */
    @Transactional(readOnly = true)
    public List<DisponibilidadDiaResponse> resumenDelDia(LocalDate fecha) {
        LocalDateTime ahora = LocalDateTime.now(ZONA_PERU);
        Map<Long, List<Bloque>> ocupadosPorCancha = reservaRepository.buscarActivasPorFecha(fecha).stream()
                .collect(Collectors.groupingBy(r -> r.getCancha().getId(),
                        Collectors.mapping(r -> new Bloque(r.getHoraInicio(), r.getHoraFin()), Collectors.toList())));
        int horasTotales = (int) Duration.between(horaApertura, horaCierre).toHours();

        return canchaRepository.findAll().stream()
                .sorted(Comparator.comparing(Cancha::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(cancha -> {
                    List<Bloque> ocupados = ocupadosPorCancha.getOrDefault(cancha.getId(), List.of());
                    int horasReservadas = 0;
                    int horasLibres = 0;
                    LocalTime proximoLibre = null;
                    boolean disponible = EstadoCancha.DISPONIBLE.name().equalsIgnoreCase(cancha.getEstado());
                    for (LocalTime inicio = horaApertura; inicio.isBefore(horaCierre); inicio = inicio.plusHours(1)) {
                        LocalTime fin = inicio.plusHours(1);
                        if (seCruzaConAlguno(inicio, fin, ocupados)) {
                            horasReservadas++;
                        } else if (disponible && !LocalDateTime.of(fecha, inicio).isBefore(ahora)) {
                            horasLibres++;
                            if (proximoLibre == null) {
                                proximoLibre = inicio;
                            }
                        }
                    }
                    return new DisponibilidadDiaResponse(cancha.getId(), cancha.getNombre(), cancha.getTipoGrass(),
                            cancha.getPrecioHora(), cancha.getEstado(), cancha.getImagenUrl(), cancha.getModalidad(),
                            cancha.getCapacidadJugadores(), fecha, horasTotales, horasReservadas, horasLibres, proximoLibre,
                            cancha.getPrecioHoraPunta());
                })
                .toList();
    }

    public ReservaResponse crearReserva(ReservaRequest solicitud) {
        EstadoReserva estado = EstadoReserva.desde(solicitud.estadoReserva(), EstadoReserva.CONFIRMADA);
        Reserva reserva = construirReserva(solicitud.idCancha(), solicitud.clienteNombre().trim(),
                solicitud.clienteTelefono(), solicitud.fechaReserva(), solicitud.horaInicio(), solicitud.horaFin(),
                estado);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /**
     * Reserva en linea del cliente que entro con Google.
     * Mismas reglas que la del administrador (horas exactas, horario de atencion, cancha DISPONIBLE,
     * sin cruces con bloqueo pesimista), pero el nombre sale de su cuenta y el estado es PENDIENTE.
     */
    public ReservaResponse crearReservaCliente(String email, ReservaClienteRequest solicitud) {
        Usuario usuario = buscarUsuario(email);
        String telefono = solicitud.clienteTelefono() == null || solicitud.clienteTelefono().isBlank()
                ? null
                : solicitud.clienteTelefono().trim();
        Reserva reserva = construirReserva(solicitud.idCancha(), usuario.getNombre(), telefono,
                solicitud.fechaReserva(), solicitud.horaInicio(), solicitud.horaFin(), EstadoReserva.PENDIENTE);
        reserva.asignarUsuario(usuario);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /** Mis reservas: solo las del usuario de la sesion. */
    @Transactional(readOnly = true)
    public List<ReservaResponse> misReservas(String email) {
        return usuarioRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .map(usuario -> reservaRepository.buscarPorUsuario(usuario.getId()).stream()
                        .map(ReservaResponse::de)
                        .toList())
                .orElse(List.of());
    }

    /**
     * El cliente cancela una reserva SUYA que aun no empieza.
     * Si la reserva es de otra persona se responde 404 (no se revela que existe).
     */
    public ReservaResponse cancelarMiReserva(String email, Long id) {
        Usuario usuario = buscarUsuario(email);
        Reserva reserva = reservaRepository.findById(id)
                .filter(r -> r.getUsuario() != null && r.getUsuario().getId().equals(usuario.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("No tienes una reserva con id " + id));

        if (EstadoReserva.CANCELADA.name().equalsIgnoreCase(reserva.getEstadoReserva())) {
            throw new IllegalStateException("La reserva #" + id + " ya estaba cancelada");
        }
        if (!LocalDateTime.of(reserva.getFechaReserva(), reserva.getHoraInicio()).isAfter(LocalDateTime.now(ZONA_PERU))) {
            throw new IllegalStateException("No se puede cancelar una reserva que ya empezo o ya paso");
        }
        if (reserva.getMetodoPago() == MetodoPago.YAPE) {
            throw new IllegalStateException(
                    "Esta reserva ya fue pagada con Yape. Comunicate con el recinto para cancelarla y solicitar la devolucion");
        }
        reserva.cambiarEstado(EstadoReserva.CANCELADA.name());
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    public ReservaResponse actualizarReserva(Long id, ReservaRequest solicitud) {
        Reserva reserva = buscar(id);
        protegerDeTorneo(reserva);
        validarHorario(solicitud.horaInicio(), solicitud.horaFin());
        Cancha cancha = buscarCanchaConBloqueo(solicitud.idCancha());

        EstadoReserva nuevo = EstadoReserva.desde(solicitud.estadoReserva(), null);
        String estado = nuevo != null ? nuevo.name() : reserva.getEstadoReserva();

        if (!EstadoReserva.CANCELADA.name().equalsIgnoreCase(estado)) {
            validarCanchaDisponible(cancha);
            List<Reserva> cruces = reservaRepository.verificarCruceHorarioExcluyendo(
                    cancha.getId(),
                    id,
                    solicitud.fechaReserva(),
                    solicitud.horaInicio(),
                    solicitud.horaFin());
            if (!cruces.isEmpty()) {
                throw new IllegalStateException(MSG_CRUCE);
            }
        }

        reserva.actualizarDatos(
                cancha,
                solicitud.clienteNombre().trim(),
                solicitud.clienteTelefono(),
                solicitud.fechaReserva(),
                solicitud.horaInicio(),
                solicitud.horaFin(),
                calcularTotal(cancha, solicitud.fechaReserva(), solicitud.horaInicio(), solicitud.horaFin()),
                estado);
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    /**
     * PATCH: cambia solo el estado.
     * - Cancelar siempre se puede y libera el horario.
     * - Reactivar una reserva CANCELADA vuelve a validar todo: que no sea un horario pasado,
     *   que la cancha esté DISPONIBLE y que nadie haya ocupado ese horario mientras tanto (409).
     */
    public ReservaResponse cambiarEstado(Long id, String estado) {
        Reserva reserva = buscar(id);
        protegerDeTorneo(reserva);
        EstadoReserva nuevo = EstadoReserva.desde(estado, null);
        EstadoReserva actual = EstadoReserva.desde(reserva.getEstadoReserva(), EstadoReserva.CONFIRMADA);

        if (actual == EstadoReserva.CANCELADA && nuevo != EstadoReserva.CANCELADA) {
            if (LocalDateTime.of(reserva.getFechaReserva(), reserva.getHoraInicio()).isBefore(LocalDateTime.now(ZONA_PERU))) {
                throw new IllegalArgumentException("No se puede reactivar una reserva de un horario que ya paso");
            }
            Cancha cancha = buscarCanchaConBloqueo(reserva.getCancha().getId());
            validarCanchaDisponible(cancha);
            List<Reserva> cruces = reservaRepository.verificarCruceHorarioExcluyendo(
                    cancha.getId(), id, reserva.getFechaReserva(), reserva.getHoraInicio(), reserva.getHoraFin());
            if (!cruces.isEmpty()) {
                throw new IllegalStateException("No se puede reactivar: " + MSG_CRUCE.toLowerCase());
            }
        }

        reserva.cambiarEstado(nuevo.name());
        return ReservaResponse.de(reservaRepository.save(reserva));
    }

    public void eliminarReserva(Long id) {
        Reserva reserva = buscar(id);
        protegerDeTorneo(reserva);
        reservaRepository.delete(reserva);
    }

    /**
     * Mejora 4: bloque de un partido de torneo. Mismas reglas que cualquier reserva (horas exactas,
     * horario de atencion, cancha DISPONIBLE, sin cruces con bloqueo pesimista → 409), pero sin costo
     * y marcada como TORNEO. La usa ProgramacionPartidoService; devuelve la entidad para enlazarla al partido.
     */
    public Reserva crearReservaDeTorneo(Long idCancha, String descripcion, LocalDate fecha, LocalTime inicio,
            LocalTime fin) {
        Reserva reserva = construirReserva(idCancha, descripcion, null, fecha, inicio, fin, EstadoReserva.CONFIRMADA);
        reserva.marcarComoTorneo();
        return reservaRepository.save(reserva);
    }

    /** Los horarios de un partido se cambian o quitan desde la gestion del torneo, no desde Reservas. */
    private static void protegerDeTorneo(Reserva reserva) {
        if (reserva.esDeTorneo()) {
            throw new IllegalStateException("Este horario es de un partido de torneo: cambialo o quitalo "
                    + "desde la gestion del campeonato (Programar cancha)");
        }
    }

    /** Ocupado publico: sin datos del cliente; en los de torneo, el partido (es informacion publica). */
    private static Bloque bloqueOcupado(Reserva r) {
        return r.esDeTorneo()
                ? new Bloque(r.getHoraInicio(), r.getHoraFin(), null, Reserva.ORIGEN_TORNEO, r.getClienteNombre())
                : new Bloque(r.getHoraInicio(), r.getHoraFin(), null, "RESERVA", null);
    }

    /** Valida todas las reglas y arma la reserva (sin guardarla). Lo usan el admin y el cliente. */
    private Reserva construirReserva(Long idCancha, String nombre, String telefono, LocalDate fecha,
            LocalTime inicio, LocalTime fin, EstadoReserva estado) {
        validarHorario(inicio, fin);
        validarQueNoEsPasado(fecha, inicio);

        // Bloquea la cancha para que dos reservas simultaneas no se crucen
        Cancha cancha = buscarCanchaConBloqueo(idCancha);
        if (estado != EstadoReserva.CANCELADA) {
            validarCanchaDisponible(cancha);
            List<Reserva> cruces = reservaRepository.verificarCruceHorario(cancha.getId(), fecha, inicio, fin);
            if (!cruces.isEmpty()) {
                throw new IllegalStateException(MSG_CRUCE);
            }
        }
        return new Reserva(cancha, nombre, telefono, fecha, inicio, fin, calcularTotal(cancha, fecha, inicio, fin),
                estado.name());
    }

    private Usuario buscarUsuario(String email) {
        return usuarioRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe la cuenta " + email + ". Inicia sesion con Google nuevamente"));
    }

    private Reserva buscar(Long id) {
        return reservaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la reserva con id " + id));
    }

    private Cancha buscarCanchaConBloqueo(Long idCancha) {
        return canchaRepository.buscarPorIdConBloqueo(idCancha)
                .orElseThrow(() -> new ResourceNotFoundException("No existe la cancha con id " + idCancha));
    }

    /** RN-02: solo se reservan canchas en estado DISPONIBLE (409 si esta en mantenimiento o inactiva). */
    private void validarCanchaDisponible(Cancha cancha) {
        if (!EstadoCancha.DISPONIBLE.name().equalsIgnoreCase(cancha.getEstado())) {
            throw new IllegalStateException("La cancha '" + cancha.getNombre()
                    + "' no esta disponible para reservas (estado: " + cancha.getEstado() + ")");
        }
    }

    /**
     * RN-01: bloques de horas exactas (ej. 18:00 a 20:00), minimo 1 hora,
     * dentro del horario de atencion.
     */
    private void validarHorario(LocalTime inicio, LocalTime fin) {
        if (!fin.isAfter(inicio)) {
            throw new IllegalArgumentException("La hora de fin debe ser posterior a la hora de inicio");
        }
        if (!esHoraExacta(inicio) || !esHoraExacta(fin)) {
            throw new IllegalArgumentException("Las reservas se hacen por horas exactas (ej. 18:00 a 20:00)");
        }
        if (inicio.isBefore(horaApertura) || fin.isAfter(horaCierre)) {
            throw new IllegalArgumentException("El horario de atencion es de " + horaApertura + " a " + horaCierre);
        }
    }

    private void validarQueNoEsPasado(LocalDate fecha, LocalTime inicio) {
        if (LocalDateTime.of(fecha, inicio).isBefore(LocalDateTime.now(ZONA_PERU))) {
            throw new IllegalArgumentException("No se puede reservar un horario que ya paso");
        }
    }

    private static boolean esHoraExacta(LocalTime hora) {
        return hora.getMinute() == 0 && hora.getSecond() == 0 && hora.getNano() == 0;
    }

    private static boolean seCruzaConAlguno(LocalTime inicio, LocalTime fin, List<Bloque> ocupados) {
        return ocupados.stream().anyMatch(b -> inicio.isBefore(b.horaFin()) && fin.isAfter(b.horaInicio()));
    }

    /**
     * total = suma hora por hora: precio normal o de hora punta segun la franja (TarifaHoraria).
     * Si la cancha no tiene precio de hora punta, es horas x precio por hora, como antes.
     */
    private Double calcularTotal(Cancha cancha, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return tarifa.total(cancha, fecha, inicio, fin);
    }
}
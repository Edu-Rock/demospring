package pe.upn.demospring.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.EquipoRequest;
import pe.upn.demospring.dto.EquipoResponse;
import pe.upn.demospring.dto.JugadorRequest;
import pe.upn.demospring.entity.Campeonato;
import pe.upn.demospring.entity.EstadoCampeonato;
import pe.upn.demospring.entity.Equipo;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.CampeonatoRepository;
import pe.upn.demospring.repository.EquipoRepository;
import pe.upn.demospring.torneo.ReglasTorneo;

/** Inscripción de equipos y jugadores en un campeonato. */
@Service
@Transactional
public class EquipoService {
    private final EquipoRepository equipoRepository;
    private final CampeonatoRepository campeonatoRepository;

    public EquipoService(EquipoRepository equipoRepository, CampeonatoRepository campeonatoRepository) {
        this.equipoRepository = equipoRepository;
        this.campeonatoRepository = campeonatoRepository;
    }

    /**
     * Equipos de un campeonato con su plantel. El teléfono del delegado solo se
     * muestra al administrador (es un dato personal).
     */
    @Transactional(readOnly = true)
    public List<EquipoResponse> listarEquipos(Long idCampeonato, boolean incluirContacto) {
        buscarCampeonato(idCampeonato);
        return equipoRepository.findByCampeonatoIdOrderByNombreAsc(idCampeonato).stream()
                .map(EquipoResponse::de)
                .map(e -> incluirContacto ? e
                        : new EquipoResponse(e.id(), e.idCampeonato(), e.nombre(), e.delegado(), null, e.grupo(),
                                e.jugadores()))
                .toList();
    }

    public EquipoResponse inscribirEquipo(Long idCampeonato, EquipoRequest solicitud) {
        Campeonato campeonato = buscarCampeonato(idCampeonato);
        validarInscripcionesAbiertas(campeonato);
        if (equipoRepository.countByCampeonatoId(idCampeonato) >= ReglasTorneo.MAX_EQUIPOS) {
            throw new IllegalStateException("El campeonato ya tiene el maximo de " + ReglasTorneo.MAX_EQUIPOS + " equipos");
        }
        String nombre = solicitud.nombre().trim();
        if (equipoRepository.existsByCampeonatoIdAndNombreIgnoreCase(idCampeonato, nombre)) {
            throw new IllegalStateException("Ya existe un equipo llamado '" + nombre + "' en este campeonato");
        }
        validarJugadores(solicitud.jugadores());

        Equipo equipo = new Equipo(campeonato, nombre, limpiar(solicitud.delegado()), limpiar(solicitud.telefono()));
        agregarJugadores(equipo, solicitud.jugadores());
        return EquipoResponse.de(equipoRepository.save(equipo));
    }

    /** Actualiza datos y reemplaza el plantel. Solo mientras las inscripciones estén abiertas. */
    public EquipoResponse actualizarEquipo(Long idEquipo, EquipoRequest solicitud) {
        Equipo equipo = buscarEquipo(idEquipo);
        Long idCampeonato = equipo.getCampeonato().getId();
        validarInscripcionesAbiertas(equipo.getCampeonato());
        String nombre = solicitud.nombre().trim();
        if (equipoRepository.existsByCampeonatoIdAndNombreIgnoreCaseAndIdNot(idCampeonato, nombre, idEquipo)) {
            throw new IllegalStateException("Ya existe un equipo llamado '" + nombre + "' en este campeonato");
        }
        validarJugadores(solicitud.jugadores());

        equipo.actualizarDatos(nombre, limpiar(solicitud.delegado()), limpiar(solicitud.telefono()));
        equipo.getJugadores().clear();
        agregarJugadores(equipo, solicitud.jugadores());
        return EquipoResponse.de(equipoRepository.save(equipo));
    }

    public void eliminarEquipo(Long idEquipo) {
        Equipo equipo = buscarEquipo(idEquipo);
        validarInscripcionesAbiertas(equipo.getCampeonato());
        equipoRepository.delete(equipo);
    }

    /** Agrega un jugador a un equipo (permitido también con el campeonato en curso). */
    public EquipoResponse agregarJugador(Long idEquipo, JugadorRequest solicitud) {
        Equipo equipo = buscarEquipo(idEquipo);
        String estado = equipo.getCampeonato().getEstado();
        if (EstadoCampeonato.FINALIZADO.name().equals(estado) || EstadoCampeonato.CANCELADO.name().equals(estado)) {
            throw new IllegalStateException("El campeonato esta " + estado + ": ya no se pueden agregar jugadores");
        }
        if (equipo.getJugadores().size() >= 30) {
            throw new IllegalStateException("Un equipo puede tener como maximo 30 jugadores");
        }
        Integer numero = solicitud.numeroCamiseta();
        if (numero != null && equipo.getJugadores().stream().anyMatch(j -> numero.equals(j.getNumeroCamiseta()))) {
            throw new IllegalStateException("El numero de camiseta " + numero + " ya esta en uso en este equipo");
        }
        equipo.agregarJugador(solicitud.nombre().trim(), numero);
        return EquipoResponse.de(equipoRepository.save(equipo));
    }

    private void agregarJugadores(Equipo equipo, List<JugadorRequest> jugadores) {
        if (jugadores == null) {
            return;
        }
        jugadores.forEach(j -> equipo.agregarJugador(j.nombre().trim(), j.numeroCamiseta()));
    }

    private void validarJugadores(List<JugadorRequest> jugadores) {
        if (jugadores == null) {
            return;
        }
        Set<Integer> numeros = new HashSet<>();
        for (JugadorRequest j : jugadores) {
            if (j.numeroCamiseta() != null && !numeros.add(j.numeroCamiseta())) {
                throw new IllegalArgumentException("El numero de camiseta " + j.numeroCamiseta() + " esta repetido");
            }
        }
    }

    private void validarInscripcionesAbiertas(Campeonato campeonato) {
        if (!EstadoCampeonato.INSCRIPCIONES.name().equals(campeonato.getEstado())) {
            throw new IllegalStateException("Las inscripciones del campeonato estan cerradas (estado: "
                    + campeonato.getEstado() + ")");
        }
    }

    private Campeonato buscarCampeonato(Long id) {
        return campeonatoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el campeonato con id " + id));
    }

    private Equipo buscarEquipo(Long id) {
        return equipoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el equipo con id " + id));
    }

    private static String limpiar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}

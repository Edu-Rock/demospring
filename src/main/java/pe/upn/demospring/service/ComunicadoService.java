package pe.upn.demospring.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.ComunicadoRequest;
import pe.upn.demospring.dto.ComunicadoResponse;
import pe.upn.demospring.dto.PageResponse;
import pe.upn.demospring.entity.Comunicado;
import pe.upn.demospring.entity.TipoComunicado;
import pe.upn.demospring.exception.ResourceNotFoundException;
import pe.upn.demospring.repository.ComunicadoRepository;

/** Comunicados del recinto: los que escribe el administrador y los avisos automaticos. */
@Service
@Transactional
public class ComunicadoService {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");
    private static final int MAX_PORTADA = 20;

    private final ComunicadoRepository repositorio;

    public ComunicadoService(ComunicadoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** GET /api/comunicados (publico): vigentes, fijados primero. */
    @Transactional(readOnly = true)
    public List<ComunicadoResponse> vigentes() {
        LocalDate hoy = hoy();
        return repositorio.buscarVigentes(hoy, PageRequest.of(0, MAX_PORTADA)).stream()
                .map(c -> ComunicadoResponse.de(c, hoy))
                .toList();
    }

    /** GET /api/comunicados/todos (ADMIN): incluye los vencidos. */
    @Transactional(readOnly = true)
    public PageResponse<ComunicadoResponse> todos(Pageable pageable) {
        LocalDate hoy = hoy();
        return PageResponse.de(repositorio.buscarTodos(pageable).map(c -> ComunicadoResponse.de(c, hoy)));
    }

    public ComunicadoResponse crear(ComunicadoRequest solicitud) {
        validarVencimiento(solicitud.venceEl());
        Comunicado comunicado = new Comunicado(solicitud.titulo().trim(), solicitud.contenido().trim(),
                TipoComunicado.desde(solicitud.tipo(), TipoComunicado.AVISO), Boolean.TRUE.equals(solicitud.fijado()),
                solicitud.venceEl(), enlace(solicitud.enlace()), false, null, LocalDateTime.now(ZONA_PERU));
        return ComunicadoResponse.de(repositorio.save(comunicado), hoy());
    }

    public ComunicadoResponse actualizar(Long id, ComunicadoRequest solicitud) {
        Comunicado comunicado = buscar(id);
        validarVencimiento(solicitud.venceEl());
        comunicado.actualizar(solicitud.titulo().trim(), solicitud.contenido().trim(),
                TipoComunicado.desde(solicitud.tipo(), comunicado.getTipo()), Boolean.TRUE.equals(solicitud.fijado()),
                solicitud.venceEl(), enlace(solicitud.enlace()));
        return ComunicadoResponse.de(repositorio.save(comunicado), hoy());
    }

    /** PATCH: solo fija o desfija. */
    public ComunicadoResponse fijar(Long id, boolean fijado) {
        Comunicado comunicado = buscar(id);
        comunicado.fijar(fijado);
        return ComunicadoResponse.de(repositorio.save(comunicado), hoy());
    }

    public void eliminar(Long id) {
        repositorio.delete(buscar(id));
    }

    /**
     * Publica un aviso automatico. Antes vence los avisos automaticos anteriores del mismo tema
     * (ej. "cancha:3"): asi en la portada solo queda el mas reciente.
     */
    public Comunicado publicarAutomatico(String referencia, TipoComunicado tipo, String titulo, String contenido,
            String enlace, LocalDate venceEl, boolean fijado) {
        LocalDate hoy = hoy();
        repositorio.findByReferenciaAndAutomaticoTrue(referencia).stream()
                .filter(anterior -> anterior.vigente(hoy))
                .forEach(anterior -> anterior.vencer(hoy));
        String tituloCorto = titulo.length() > 120 ? titulo.substring(0, 117) + "..." : titulo;
        String contenidoCorto = contenido.length() > 1000 ? contenido.substring(0, 997) + "..." : contenido;
        return repositorio.save(new Comunicado(tituloCorto, contenidoCorto, tipo, fijado, venceEl, enlace, true,
                referencia, LocalDateTime.now(ZONA_PERU)));
    }

    /** Vence (sin publicar otro) los avisos automaticos vigentes de un tema. */
    public void vencerAutomaticos(String referencia) {
        LocalDate hoy = hoy();
        repositorio.findByReferenciaAndAutomaticoTrue(referencia).stream()
                .filter(anterior -> anterior.vigente(hoy))
                .forEach(anterior -> anterior.vencer(hoy));
    }

    private Comunicado buscar(Long id) {
        return repositorio.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No existe el comunicado con id " + id));
    }

    private void validarVencimiento(LocalDate venceEl) {
        if (venceEl != null && venceEl.isBefore(hoy())) {
            throw new IllegalArgumentException("La fecha de vencimiento no puede estar en el pasado");
        }
    }

    private static String enlace(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static LocalDate hoy() {
        return LocalDate.now(ZONA_PERU);
    }
}
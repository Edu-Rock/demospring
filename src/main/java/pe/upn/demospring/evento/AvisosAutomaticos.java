package pe.upn.demospring.evento;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import pe.upn.demospring.entity.TipoComunicado;
import pe.upn.demospring.service.ComunicadoService;

/**
 * Escucha los eventos del sistema (Spring ApplicationEvents) y publica comunicados automaticos.
 *
 * Los servicios de campeonatos, torneo y canchas NO conocen a los comunicados: solo publican un evento
 * ("se creo un campeonato"). Esta clase decide que aviso mostrar. Asi cada modulo queda desacoplado
 * y agregar un aviso nuevo no obliga a tocar la logica del torneo.
 *
 * @EventListener corre en la misma transaccion: si la operacion falla, el aviso tampoco se guarda.
 */
@Component
public class AvisosAutomaticos {
    private static final ZoneId ZONA_PERU = ZoneId.of("America/Lima");

    private final ComunicadoService comunicados;

    public AvisosAutomaticos(ComunicadoService comunicados) {
        this.comunicados = comunicados;
    }

    @EventListener
    public void campeonatoCreado(CampeonatoCreadoEvento e) {
        String premio = e.premio() != null && e.premio() > 0
                ? " Premio: S/ " + String.format(Locale.ROOT, "%.2f", e.premio()) + "."
                : "";
        comunicados.publicarAutomatico("campeonato:" + e.idCampeonato(), TipoComunicado.TORNEO,
                "Inscripciones abiertas: " + e.nombre(),
                "Arma tu equipo e inscríbete en el recinto. El campeonato empieza el " + e.fechaInicio() + "." + premio,
                "/campeonatos/" + e.idCampeonato(), e.fechaInicio(), false);
    }

    @EventListener
    public void fixtureGenerado(FixtureGeneradoEvento e) {
        comunicados.publicarAutomatico("campeonato:" + e.idCampeonato(), TipoComunicado.TORNEO,
                "¡Arranca " + e.nombre() + "!",
                "Ya se sortearon los grupos: " + e.equipos() + " equipos y " + e.partidos()
                        + " partidos en la fase de grupos. Revisa el fixture y la tabla de posiciones.",
                "/campeonatos/" + e.idCampeonato(), e.fechaFin(), false);
    }

    @EventListener
    public void llavesGeneradas(LlavesGeneradasEvento e) {
        comunicados.publicarAutomatico("campeonato:" + e.idCampeonato(), TipoComunicado.TORNEO,
                e.nombre() + ": empiezan las eliminatorias",
                "Terminó la fase de grupos. Los clasificados ya juegan " + nombreFase(e.fase())
                        + ". ¡Mira las llaves y apoya a tu equipo!",
                "/campeonatos/" + e.idCampeonato(), e.fechaFin(), false);
    }

    @EventListener
    public void campeonDeclarado(CampeonDeclaradoEvento e) {
        comunicados.publicarAutomatico("campeonato:" + e.idCampeonato(), TipoComunicado.TORNEO,
                e.campeon() + " es campeón de " + e.nombre(),
                "¡Felicitaciones a " + e.campeon() + "! Gracias a todos los equipos por participar."
                        + " Revisa los resultados y la tabla de goleadores.",
                "/campeonatos/" + e.idCampeonato(), hoy().plusDays(15), true);
    }

    @EventListener
    public void canchaEstadoCambiado(CanchaEstadoCambiadoEvento e) {
        if (e.nuevo().equals(e.anterior())) {
            return;
        }
        String referencia = "cancha:" + e.idCancha();
        switch (e.nuevo()) {
            case "MANTENIMIENTO" -> comunicados.publicarAutomatico(referencia, TipoComunicado.CANCHA,
                    e.nombre() + " en mantenimiento",
                    "La cancha " + e.nombre() + " no recibe reservas por mantenimiento. Te avisaremos cuando vuelva a estar"
                            + " disponible. Puedes reservar otra cancha del recinto.",
                    "/reservar", null, false);
            case "INACTIVA" -> comunicados.publicarAutomatico(referencia, TipoComunicado.CANCHA,
                    e.nombre() + " fuera de servicio",
                    "La cancha " + e.nombre() + " no está disponible por ahora. Puedes reservar otra cancha del recinto.",
                    "/reservar", null, false);
            case "DISPONIBLE" -> comunicados.publicarAutomatico(referencia, TipoComunicado.CANCHA,
                    e.nombre() + " vuelve a estar disponible",
                    "¡Ya puedes reservar de nuevo la cancha " + e.nombre() + "!",
                    "/reservar?cancha=" + e.idCancha(), hoy().plusDays(3), false);
            default -> comunicados.vencerAutomaticos(referencia);
        }
    }

    private static String nombreFase(String fase) {
        return switch (fase) {
            case "CUARTOS" -> "los cuartos de final";
            case "SEMIFINAL" -> "las semifinales";
            case "FINAL" -> "la final";
            default -> fase.toLowerCase(Locale.ROOT);
        };
    }

    private static LocalDate hoy() {
        return LocalDate.now(ZONA_PERU);
    }
}
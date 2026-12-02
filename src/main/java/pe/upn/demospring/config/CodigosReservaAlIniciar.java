package pe.upn.demospring.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import pe.upn.demospring.service.AsistenciaService;

/**
 * Al arrancar, da codigo de check-in a las reservas de hoy en adelante que no lo tienen
 * (las creadas antes de esta version). Si todas ya tienen codigo, no hace nada.
 */
@Component
public class CodigosReservaAlIniciar implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CodigosReservaAlIniciar.class);

    private final AsistenciaService asistenciaService;

    public CodigosReservaAlIniciar(AsistenciaService asistenciaService) {
        this.asistenciaService = asistenciaService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int asignados = asistenciaService.asignarCodigosFaltantes();
        if (asignados > 0) {
            log.info("Se asigno codigo de check-in a {} reservas existentes", asignados);
        }
    }
}

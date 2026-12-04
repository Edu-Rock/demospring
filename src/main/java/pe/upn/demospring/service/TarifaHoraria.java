package pe.upn.demospring.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import pe.upn.demospring.entity.Cancha;

/**
 * Precio por franja horaria (mejora 2).
 * - Hora punta: desde app.reservas.hora-punta-desde (18:00 por defecto) y, si
 *   app.reservas.punta-fines-de-semana=true, todo el sabado y el domingo.
 * - En hora punta se cobra el precioHoraPunta de la cancha; si la cancha no tiene, siempre el precio normal.
 * - El total se calcula hora por hora: 17:00-19:00 entre semana = 1 h normal + 1 h punta.
 */
@Component
public class TarifaHoraria {
    private final LocalTime horaPuntaDesde;
    private final boolean puntaFinesDeSemana;

    public TarifaHoraria(
            @Value("${app.reservas.hora-punta-desde:18:00}") String horaPuntaDesde,
            @Value("${app.reservas.punta-fines-de-semana:true}") boolean puntaFinesDeSemana) {
        this.horaPuntaDesde = LocalTime.parse(horaPuntaDesde.trim());
        this.puntaFinesDeSemana = puntaFinesDeSemana;
    }

    public LocalTime getHoraPuntaDesde() {
        return horaPuntaDesde;
    }

    /** true si ese dia es hora punta completa (sabado o domingo). */
    public boolean puntaTodoElDia(LocalDate fecha) {
        DayOfWeek dia = fecha.getDayOfWeek();
        return puntaFinesDeSemana && (dia == DayOfWeek.SATURDAY || dia == DayOfWeek.SUNDAY);
    }

    /** true si la hora que empieza en "inicio" de esa fecha es hora punta. */
    public boolean esHoraPunta(LocalDate fecha, LocalTime inicio) {
        return puntaTodoElDia(fecha) || !inicio.isBefore(horaPuntaDesde);
    }

    /** Precio de la hora que empieza en "inicio". */
    public double precioDeLaHora(Cancha cancha, LocalDate fecha, LocalTime inicio) {
        Double punta = cancha.getPrecioHoraPunta();
        return punta != null && esHoraPunta(fecha, inicio) ? punta : cancha.getPrecioHora();
    }

    /**
     * Total de la reserva [inicio, fin) sumando tramo por tramo (de hora en hora), redondeado a 2 decimales.
     * Ej.: 80 normal y 100 punta, de 17:00 a 19:00 un martes = 80 + 100 = 180.
     */
    public Double total(Cancha cancha, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        BigDecimal total = BigDecimal.ZERO;
        LocalTime hora = inicio;
        while (hora.isBefore(fin)) {
            LocalTime siguiente = hora.plusHours(1);
            LocalTime finTramo = siguiente.isAfter(fin) || siguiente.isBefore(hora) ? fin : siguiente;
            long minutos = Duration.between(hora, finTramo).toMinutes();
            total = total.add(BigDecimal.valueOf(precioDeLaHora(cancha, fecha, hora))
                    .multiply(BigDecimal.valueOf(minutos))
                    .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP));
            hora = finTramo;
        }
        return total.setScale(2, RoundingMode.HALF_UP).doubleValue();
    }
}

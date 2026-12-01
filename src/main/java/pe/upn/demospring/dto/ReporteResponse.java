package pe.upn.demospring.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Reporte de gestión de un período (solo administrador). Solo cuenta reservas no canceladas,
 * salvo "canceladas" y "tasaCancelacion".
 */
public record ReporteResponse(
        LocalDate desde,
        LocalDate hasta,
        Indicadores indicadores,
        List<Mes> ingresosPorMes,
        List<PorCancha> porCancha,
        MapaCalor mapaCalor,
        List<Cliente> clientesFrecuentes,
        List<PorMetodo> porMetodo) {

    /**
     * @param ocupacion        % de horas reservadas sobre las horas disponibles (canchas × horas de atención × días)
     * @param ticketPromedio   ingreso promedio por reserva
     * @param tasaCancelacion  % de reservas canceladas sobre el total registrado en el período
     */
    public record Indicadores(
            double ingresos,
            long reservas,
            long horasReservadas,
            double ocupacion,
            double ticketPromedio,
            long canceladas,
            double tasaCancelacion) {
    }

    /** mes en formato "yyyy-MM". */
    public record Mes(String mes, double ingresos, long reservas) {
    }

    public record PorCancha(Long idCancha, String cancha, long reservas, long horas, double ingresos, double ocupacion) {
    }

    /**
     * Horas reservadas por día de la semana y hora del día.
     * valores[d][h]: d = 0 lunes … 6 domingo; h = índice dentro de "horas" (08, 09, … 22).
     */
    public record MapaCalor(List<String> dias, List<Integer> horas, List<List<Integer>> valores, int maximo) {
    }

    /**
     * Ingresos por medio de pago (reservas no canceladas).
     * metodo: YAPE, EFECTIVO (cobrado en el recinto o confirmado por el administrador) o POR_COBRAR (PENDIENTE sin pago).
     */
    public record PorMetodo(String metodo, long reservas, double ingresos) {
    }

    public record Cliente(String nombre, String telefono, long reservas, long horas, double gasto) {
    }
}
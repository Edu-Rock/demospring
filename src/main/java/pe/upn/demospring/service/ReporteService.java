package pe.upn.demospring.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.upn.demospring.dto.ReporteResponse;
import pe.upn.demospring.dto.ReporteResponse.Cliente;
import pe.upn.demospring.dto.ReporteResponse.Indicadores;
import pe.upn.demospring.dto.ReporteResponse.MapaCalor;
import pe.upn.demospring.dto.ReporteResponse.Mes;
import pe.upn.demospring.dto.ReporteResponse.PorCancha;
import pe.upn.demospring.dto.ReporteResponse.PorMetodo;
import pe.upn.demospring.entity.Cancha;
import pe.upn.demospring.entity.EstadoReserva;
import pe.upn.demospring.entity.Reserva;
import pe.upn.demospring.repository.CanchaRepository;
import pe.upn.demospring.repository.ReservaRepository;

/**
 * Reportes de gestión (solo lectura). Todo se calcula en el backend a partir de las reservas del período:
 * una consulta para las reservas (con su cancha) y otra para las canchas.
 */
@Service
@Transactional(readOnly = true)
public class ReporteService {
    private static final int MAX_DIAS = 366;
    private static final int TOP_CLIENTES = 10;
    private static final List<String> NOMBRES_DIAS = List.of("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom");

    private final ReservaRepository reservaRepository;
    private final CanchaRepository canchaRepository;
    private final LocalTime horaApertura;
    private final LocalTime horaCierre;

    public ReporteService(
            ReservaRepository reservaRepository,
            CanchaRepository canchaRepository,
            @Value("${app.reservas.hora-apertura:08:00}") String horaApertura,
            @Value("${app.reservas.hora-cierre:23:00}") String horaCierre) {
        this.reservaRepository = reservaRepository;
        this.canchaRepository = canchaRepository;
        this.horaApertura = LocalTime.parse(horaApertura.trim());
        this.horaCierre = LocalTime.parse(horaCierre.trim());
    }

    public ReporteResponse resumen(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        List<Reserva> todas = reservaRepository.buscarPorRango(desde, hasta);
        List<Reserva> activas = todas.stream().filter(r -> !esCancelada(r)).toList();
        List<Cancha> canchas = canchaRepository.findAll();

        long dias = ChronoUnit.DAYS.between(desde, hasta) + 1;
        long horasPorDia = Duration.between(horaApertura, horaCierre).toHours();
        long capacidadPorCancha = dias * horasPorDia;

        // ---- Indicadores ----
        double ingresos = activas.stream().mapToDouble(Reserva::getTotalPago).sum();
        long horasReservadas = activas.stream().mapToLong(ReporteService::horas).sum();
        long canceladas = todas.size() - activas.size();
        Indicadores indicadores = new Indicadores(
                redondear(ingresos),
                activas.size(),
                horasReservadas,
                porcentaje(horasReservadas, capacidadPorCancha * canchas.size()),
                activas.isEmpty() ? 0 : redondear(ingresos / activas.size()),
                canceladas,
                porcentaje(canceladas, todas.size()));

        // ---- Ingresos por mes (incluye meses sin reservas) ----
        Map<String, List<Reserva>> porMes = activas.stream()
                .collect(Collectors.groupingBy(r -> YearMonth.from(r.getFechaReserva()).toString()));
        List<Mes> meses = new ArrayList<>();
        for (YearMonth m = YearMonth.from(desde); !m.isAfter(YearMonth.from(hasta)); m = m.plusMonths(1)) {
            List<Reserva> delMes = porMes.getOrDefault(m.toString(), List.of());
            meses.add(new Mes(m.toString(), redondear(delMes.stream().mapToDouble(Reserva::getTotalPago).sum()),
                    delMes.size()));
        }

        // ---- Por cancha (todas, aunque no tengan reservas) ----
        Map<Long, List<Reserva>> porCanchaMapa = activas.stream()
                .collect(Collectors.groupingBy(r -> r.getCancha().getId()));
        List<PorCancha> porCancha = canchas.stream()
                .sorted(Comparator.comparing(Cancha::getNombre, String.CASE_INSENSITIVE_ORDER))
                .map(c -> {
                    List<Reserva> rs = porCanchaMapa.getOrDefault(c.getId(), List.of());
                    long h = rs.stream().mapToLong(ReporteService::horas).sum();
                    return new PorCancha(c.getId(), c.getNombre(), rs.size(), h,
                            redondear(rs.stream().mapToDouble(Reserva::getTotalPago).sum()),
                            porcentaje(h, capacidadPorCancha));
                })
                .toList();

        return new ReporteResponse(desde, hasta, indicadores, meses, porCancha, mapaCalor(activas),
                clientesFrecuentes(activas), porMetodo(activas));
    }

    /** CSV con el detalle de reservas del período (incluye canceladas). Con BOM para que Excel lea las tildes. */
    public String csv(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("id;fecha;hora_inicio;hora_fin;horas;cancha;cliente;telefono;total;estado;metodo_pago\n");
        for (Reserva r : reservaRepository.buscarPorRango(desde, hasta)) {
            sb.append(r.getId()).append(';')
                    .append(r.getFechaReserva()).append(';')
                    .append(r.getHoraInicio()).append(';')
                    .append(r.getHoraFin()).append(';')
                    .append(horas(r)).append(';')
                    .append(celda(r.getCancha().getNombre())).append(';')
                    .append(celda(r.getClienteNombre())).append(';')
                    .append(celda(r.getClienteTelefono())).append(';')
                    .append(String.format(Locale.ROOT, "%.2f", r.getTotalPago())).append(';')
                    .append(r.getEstadoReserva()).append(';')
                    .append(metodo(r)).append('\n');
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------

    /**
     * Yape vs efectivo (fase 6). Las reservas CONFIRMADAS sin pago registrado son las que el administrador
     * anoto antes de esta version o confirmo en el recinto: se cuentan como EFECTIVO.
     * Las PENDIENTES sin pago son POR_COBRAR.
     */
    private List<PorMetodo> porMetodo(List<Reserva> activas) {
        Map<String, List<Reserva>> grupos = activas.stream().collect(Collectors.groupingBy(ReporteService::metodo));
        return List.of("YAPE", "EFECTIVO", "POR_COBRAR").stream()
                .map(m -> {
                    List<Reserva> rs = grupos.getOrDefault(m, List.of());
                    return new PorMetodo(m, rs.size(), redondear(rs.stream().mapToDouble(Reserva::getTotalPago).sum()));
                })
                .toList();
    }

    private static String metodo(Reserva r) {
        if (r.getMetodoPago() != null) {
            return r.getMetodoPago().name();
        }
        if (esCancelada(r)) {
            return "SIN_PAGO";
        }
        return EstadoReserva.PENDIENTE.name().equalsIgnoreCase(r.getEstadoReserva()) ? "POR_COBRAR" : "EFECTIVO";
    }

    private MapaCalor mapaCalor(List<Reserva> activas) {
        List<Integer> horas = new ArrayList<>();
        for (LocalTime h = horaApertura; h.isBefore(horaCierre); h = h.plusHours(1)) {
            horas.add(h.getHour());
        }
        int[][] valores = new int[7][horas.size()];
        for (Reserva r : activas) {
            int d = r.getFechaReserva().getDayOfWeek().getValue() - 1; // lunes = 0
            for (LocalTime h = r.getHoraInicio(); h.isBefore(r.getHoraFin()); h = h.plusHours(1)) {
                int i = horas.indexOf(h.getHour());
                if (i >= 0) {
                    valores[d][i]++;
                }
            }
        }
        int maximo = 0;
        List<List<Integer>> filas = new ArrayList<>();
        for (int d = 0; d < 7; d++) {
            List<Integer> fila = new ArrayList<>();
            for (int v : valores[d]) {
                fila.add(v);
                maximo = Math.max(maximo, v);
            }
            filas.add(fila);
        }
        return new MapaCalor(NOMBRES_DIAS, horas, filas, maximo);
    }

    /** Agrupa por nombre (sin mayúsculas ni espacios extra) y teléfono. */
    private static List<Cliente> clientesFrecuentes(List<Reserva> activas) {
        Map<String, List<Reserva>> porCliente = activas.stream().collect(Collectors.groupingBy(
                r -> r.getClienteNombre().trim().toLowerCase().replaceAll("\\s+", " ") + "|"
                        + (r.getClienteTelefono() == null ? "" : r.getClienteTelefono().replaceAll("\\s+", "")),
                LinkedHashMap::new, Collectors.toList()));
        return porCliente.values().stream()
                .map(rs -> new Cliente(rs.get(0).getClienteNombre().trim(), rs.get(0).getClienteTelefono(), rs.size(),
                        rs.stream().mapToLong(ReporteService::horas).sum(),
                        redondear(rs.stream().mapToDouble(Reserva::getTotalPago).sum())))
                .sorted(Comparator.comparingLong(Cliente::reservas).reversed()
                        .thenComparing(Comparator.comparingDouble(Cliente::gasto).reversed())
                        .thenComparing(Cliente::nombre, String.CASE_INSENSITIVE_ORDER))
                .limit(TOP_CLIENTES)
                .toList();
    }

    private static void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Las fechas 'desde' y 'hasta' son obligatorias");
        }
        if (hasta.isBefore(desde)) {
            throw new IllegalArgumentException("La fecha 'hasta' no puede ser anterior a 'desde'");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAX_DIAS) {
            throw new IllegalArgumentException("El periodo del reporte no puede superar " + MAX_DIAS + " dias");
        }
    }

    private static boolean esCancelada(Reserva r) {
        return EstadoReserva.CANCELADA.name().equalsIgnoreCase(r.getEstadoReserva());
    }

    private static long horas(Reserva r) {
        return Duration.between(r.getHoraInicio(), r.getHoraFin()).toHours();
    }

    private static double porcentaje(long parte, long total) {
        return total == 0 ? 0 : redondear(parte * 100.0 / total);
    }

    private static double redondear(double valor) {
        return BigDecimal.valueOf(valor).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    /** Evita que un ";" o salto de línea en un nombre rompa el CSV. */
    private static String celda(String valor) {
        if (valor == null) {
            return "";
        }
        String limpio = valor.replace('\n', ' ').replace('\r', ' ');
        return limpio.contains(";") || limpio.contains("\"") ? "\"" + limpio.replace("\"", "\"\"") + "\"" : limpio;
    }

}
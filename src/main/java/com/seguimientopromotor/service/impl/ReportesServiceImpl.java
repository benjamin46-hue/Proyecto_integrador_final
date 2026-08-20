package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.response.AlumnoDto;
import com.seguimientopromotor.dto.response.ColegioDto;
import com.seguimientopromotor.dto.response.ConteoDto;
import com.seguimientopromotor.dto.response.ReportesDto;
import com.seguimientopromotor.dto.response.ResumenPromotorDto;
import com.seguimientopromotor.dto.response.VisitaDto;
import com.seguimientopromotor.model.Alumno;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.service.AlumnoService;
import com.seguimientopromotor.service.ColegioService;
import com.seguimientopromotor.service.ReportesService;
import com.seguimientopromotor.service.VisitaService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportesServiceImpl implements ReportesService {

    private final VisitaService visitaService;
    private final AlumnoService alumnoService;
    private final ColegioService colegioService;

    public ReportesServiceImpl(VisitaService visitaService, AlumnoService alumnoService,
                               ColegioService colegioService) {
        this.visitaService = visitaService;
        this.alumnoService = alumnoService;
        this.colegioService = colegioService;
    }

    @Override
    public ReportesDto generarReporte(LocalDate desde, LocalDate hasta, String promotor) {
        // ===== 1. Visitas del período (datos reales filtrados) =====
        List<VisitaDto> visitas = visitaService.findAll().stream()
                .filter(v -> desde == null || (v.getFechaProgramada() != null && !v.getFechaProgramada().isBefore(desde)))
                .filter(v -> hasta == null || (v.getFechaProgramada() != null && !v.getFechaProgramada().isAfter(hasta)))
                .filter(v -> promotor == null || promotor.isBlank() || promotor.equals(v.getEmpleadoNombre()))
                .toList();

        long realizadas = visitas.stream().filter(ReportesServiceImpl::esEjecutada).count();
        long verificadas = visitas.stream()
                .filter(v -> v.getEstado() == Visita.EstadoVisita.VERIFICADA).count();
        long pendientes = visitas.stream()
                .filter(v -> v.getEstado() == Visita.EstadoVisita.PENDIENTE).count();
        long canceladas = visitas.stream()
                .filter(v -> v.getEstado() == Visita.EstadoVisita.CANCELADA).count();
        long instituciones = visitas.stream()
                .map(VisitaDto::getColegioDestino).filter(Objects::nonNull).distinct().count();
        long evidencias = visitas.stream()
                .filter(v -> tieneEvidencia(v)).count();
        int tasaCumplimiento = tasa(realizadas, pendientes);

        // ===== 2. Alumnos del período (relación Alumno ↔ promotor / fecha) =====
        List<AlumnoDto> alumnosFiltrados = alumnoService.findAll(Sort.unsorted()).stream()
                .filter(a -> desde == null || (a.getFechaRegistro() != null && !a.getFechaRegistro().isBefore(desde)))
                .filter(a -> hasta == null || (a.getFechaRegistro() != null && !a.getFechaRegistro().isAfter(hasta)))
                .filter(a -> promotor == null || promotor.isBlank() || promotor.equals(a.getPromotorNombre()))
                .toList();
        Map<String, Long> alumnosPorPromotor = alumnosFiltrados.stream()
                .collect(Collectors.groupingBy(
                        a -> a.getPromotorNombre() != null ? a.getPromotorNombre() : "Sin asignar",
                        LinkedHashMap::new, Collectors.counting()));

        // ===== 3. Resumen por promotor (ejecutadas, pendientes, instituciones, evidencias, alumnos, tasa) =====
        Map<String, long[]> conteo = new LinkedHashMap<>();      // [ejecutadas, pendientes, evidencias]
        Map<String, Set<String>> institMap = new LinkedHashMap<>();
        for (VisitaDto v : visitas) {
            String nombre = v.getEmpleadoNombre() != null ? v.getEmpleadoNombre() : "Sin asignar";
            conteo.computeIfAbsent(nombre, k -> new long[]{0, 0, 0});
            institMap.computeIfAbsent(nombre, k -> new LinkedHashSet<>());
            if (esEjecutada(v))                       conteo.get(nombre)[0]++;
            if (v.getEstado() == Visita.EstadoVisita.PENDIENTE) conteo.get(nombre)[1]++;
            if (tieneEvidencia(v))                    conteo.get(nombre)[2]++;
            if (v.getColegioDestino() != null)        institMap.get(nombre).add(v.getColegioDestino());
        }
        // Promotores que sólo registraron alumnos (sin visitas) también aparecen en el resumen
        alumnosPorPromotor.keySet().forEach(n -> {
            conteo.computeIfAbsent(n, k -> new long[]{0, 0, 0});
            institMap.computeIfAbsent(n, k -> new LinkedHashSet<>());
        });

        List<ResumenPromotorDto> resumen = conteo.entrySet().stream()
                .map(e -> new ResumenPromotorDto(
                        e.getKey(),
                        e.getValue()[0],                                   // ejecutadas
                        e.getValue()[1],                                   // pendientes
                        new ArrayList<>(institMap.get(e.getKey())),
                        e.getValue()[2],                                   // evidencias
                        alumnosPorPromotor.getOrDefault(e.getKey(), 0L),
                        tasa(e.getValue()[0], e.getValue()[1])))
                .sorted(Comparator.comparingLong(ResumenPromotorDto::getVisitas).reversed())
                .toList();

        // ===== 4. Relaciones con otras entidades =====
        List<ConteoDto> visitasPorDistrito = agruparPorDistrito(visitas);
        List<ConteoDto> alumnosPorInteres  = agruparPorInteres(alumnosFiltrados);

        return new ReportesDto(visitas, visitas.size(), realizadas, verificadas, pendientes,
                canceladas, instituciones, evidencias, alumnosFiltrados.size(),
                tasaCumplimiento, resumen, visitasPorDistrito, alumnosPorInteres);
    }

    /** Visitas agrupadas por distrito del colegio destino (Visita → Colegio.distrito). */
    private List<ConteoDto> agruparPorDistrito(List<VisitaDto> visitas) {
        Map<String, String> distritoDeColegio = colegioService.findAll().stream()
                .filter(c -> c.getNombre() != null && c.getDistrito() != null && !c.getDistrito().isBlank())
                .collect(Collectors.toMap(ColegioDto::getNombre, ColegioDto::getDistrito, (a, b) -> a));

        Map<String, Long> porDistrito = new HashMap<>();
        for (VisitaDto v : visitas) {
            String distrito = resolverDistrito(v.getColegioDestino(), distritoDeColegio);
            porDistrito.merge(distrito, 1L, Long::sum);
        }
        return porDistrito.entrySet().stream()
                .map(e -> new ConteoDto(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(ConteoDto::getValor).reversed())
                .toList();
    }

    /** Alumnos agrupados por nivel de interés (Alumno.nivelInteres), en orden Alto→Bajo. */
    private List<ConteoDto> agruparPorInteres(List<AlumnoDto> alumnos) {
        Map<Alumno.NivelInteres, Long> porNivel = alumnos.stream()
                .filter(a -> a.getNivelInteres() != null)
                .collect(Collectors.groupingBy(AlumnoDto::getNivelInteres, Collectors.counting()));
        List<ConteoDto> resultado = new ArrayList<>();
        for (Alumno.NivelInteres nivel : Alumno.NivelInteres.values())
            resultado.add(new ConteoDto(etiquetaNivel(nivel), porNivel.getOrDefault(nivel, 0L)));
        return resultado;
    }

    private String resolverDistrito(String colegioDestino, Map<String, String> mapa) {
        if (colegioDestino == null || colegioDestino.isBlank()) return "Sin distrito";
        String nombre = colegioDestino.split("—")[0].trim();
        String distrito = mapa.get(nombre);
        if (distrito != null) return distrito;
        // Formato legado "Nombre — Distrito": el distrito viene después del guion largo
        String[] parts = colegioDestino.split("—");
        if (parts.length > 1 && !parts[1].trim().isBlank()) return parts[1].trim();
        return "Otros";
    }

    private String etiquetaNivel(Alumno.NivelInteres nivel) {
        return switch (nivel) {
            case ALTO -> "Alto";
            case MEDIO -> "Medio";
            case BAJO -> "Bajo";
        };
    }

    private static boolean esEjecutada(VisitaDto v) {
        return v.getEstado() == Visita.EstadoVisita.REALIZADA
            || v.getEstado() == Visita.EstadoVisita.VERIFICADA;
    }

    private static boolean tieneEvidencia(VisitaDto v) {
        return v.getEvidenciaFoto() != null && !v.getEvidenciaFoto().isBlank();
    }

    /** % de visitas ejecutadas sobre las activas (ejecutadas + pendientes); las canceladas no cuentan. */
    private static int tasa(long ejecutadas, long pendientes) {
        long activas = ejecutadas + pendientes;
        return activas == 0 ? 0 : (int) Math.round(ejecutadas * 100.0 / activas);
    }
}

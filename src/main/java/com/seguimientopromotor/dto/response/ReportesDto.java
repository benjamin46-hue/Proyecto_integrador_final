package com.seguimientopromotor.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportesDto {
    private List<VisitaDto> visitas;
    private long totalVisitas;
    private long realizadas;      // REALIZADA + VERIFICADA
    private long verificadas;     // solo VERIFICADA (subconjunto de realizadas)
    private long pendientes;
    private long canceladas;
    private long instituciones;
    private long evidencias;
    private long totalAlumnos;
    private int  tasaCumplimiento; // % de visitas activas (no canceladas) ya ejecutadas

    private List<ResumenPromotorDto> resumenPromotores;

    // Agregaciones que explotan las relaciones con otras entidades
    private List<ConteoDto> visitasPorDistrito; // Visita → Colegio.distrito
    private List<ConteoDto> alumnosPorInteres;  // Alumno.nivelInteres
}

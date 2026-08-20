package com.seguimientopromotor.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * Proyección de un colegio para el mapa de cobertura:
 * además de sus datos base lleva la actividad comercial derivada
 * de las visitas (próxima programada, última realizada, alumnos captados).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ColegioMapaDto {
    private Long id;
    private String nombre;
    private String direccion;
    private String distrito;
    private String contacto;
    private String telefono;
    private Double latitud;
    private Double longitud;
    private String estado;          // ACTIVO / INACTIVO

    /**
     * Clasificación para el color del pin:
     * PROGRAMADA — tiene visita pendiente
     * RECIENTE   — última visita hace ≤ 30 días
     * ANTIGUA    — última visita hace más de 30 días
     * NUNCA      — sin visitas realizadas
     * INACTIVO   — colegio desactivado
     */
    private String actividad;

    private String proximaVisita;   // "12/06 09:00 · Pablo de Tarso" o null
    private String ultimaVisita;    // "10/05/2026" o null
    private long alumnos;           // alumnos captados en este colegio
    private long visitasRealizadas; // realizadas + verificadas
}

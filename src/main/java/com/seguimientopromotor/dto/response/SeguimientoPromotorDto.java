package com.seguimientopromotor.dto.response;

import com.seguimientopromotor.model.UbicacionGps;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Estado de seguimiento de un promotor para el mapa de cobertura.
 *
 * A diferencia de {@link UbicacionGpsDto}, esta proyección parte de la entidad
 * Usuario (todos los promotores activos), no de la tabla de ubicaciones. Así un
 * promotor recién creado aparece en el roster como "sin ubicación" aunque todavía
 * no haya reportado GPS. Las coordenadas son anulables justamente por ese caso.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SeguimientoPromotorDto {
    private String nombre;
    private String zona;
    private Double latitud;       // null = nunca reportó GPS
    private Double longitud;      // null = nunca reportó GPS
    private UbicacionGps.EstadoSenal estado;   // INACTIVO si no hay reporte
    private String ultimaActualizacion;        // "Nunca ha reportado" si no hay fila GPS
    private boolean ubicado;      // true si tiene coordenadas (puede ir al mapa)
}

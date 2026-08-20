package com.seguimientopromotor.dto.response;

import com.seguimientopromotor.model.UbicacionGps;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UbicacionGpsDto {
    private Long id;
    private String usuarioNombre;
    private double latitud;
    private double longitud;
    private String zona;
    private LocalDateTime fechaHora;

    /**
     * Estado DERIVADO de la antigüedad del último reporte (no del valor guardado):
     * EN_CAMPO ≤15 min · RETRASO ≤60 min · SIN_GPS ≤8 h · INACTIVO más antiguo.
     */
    private UbicacionGps.EstadoSenal estadoSenal;

    /** Texto legible de frescura: "hace 5 min", "hace 2 h", "sin registro". */
    private String ultimaActualizacion;
}

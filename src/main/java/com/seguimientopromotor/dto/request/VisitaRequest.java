package com.seguimientopromotor.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisitaRequest {

    @NotNull(message = "La fecha programada es obligatoria")
    private LocalDate fechaProgramada;

    @NotNull(message = "La hora estimada es obligatoria")
    private LocalTime horaEstimada;

    @NotBlank(message = "El tipo de visita es obligatorio")
    private String tipoVisita;

    @NotBlank(message = "El colegio destino es obligatorio")
    private String colegioDestino;

    private String instrucciones;
    private String prioridad;
    private String empleadoNombre;
    private String empleadoId;
}

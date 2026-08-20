package com.seguimientopromotor.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransporteRequest {

    @NotBlank(message = "El tipo de vehículo es obligatorio")
    private String tipo;

    @NotBlank(message = "La placa es obligatoria")
    private String placa;

    @NotBlank(message = "El conductor es obligatorio")
    private String conductor;

    @NotNull(message = "La capacidad es obligatoria")
    @Min(value = 1, message = "La capacidad debe ser al menos 1")
    private Integer capacidad;

    @NotBlank(message = "La zona de cobertura es obligatoria")
    private String zonaCobertura;
    // La asignación a promotor ya no se hace aquí: ocurre automáticamente
    // cuando una visita reserva el vehículo.
}

package com.seguimientopromotor.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ColegioRequest {

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotBlank(message = "La dirección es obligatoria")
    private String direccion;

    @NotBlank(message = "El distrito es obligatorio")
    private String distrito;

    private String nombreContacto;
    private String telefono;
    private Double latitud;   // del pin del mini-mapa (puede venir vacío)
    private Double longitud;
}

package com.seguimientopromotor.dto.response;

import com.seguimientopromotor.model.Transporte;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransporteDto {
    private Long id;
    private String tipo;
    private String placa;
    private String conductor;
    private int capacidad;
    private String zonaCobertura;
    private List<String> distritos;   // zonaCobertura ya partida por " - " (para los chips)
    private Transporte.EstadoTransporte estado;

    // Derivados de la próxima visita pendiente que reservó este vehículo
    private String asignadoA;      // nombre del promotor (null si libre)
    private String destinoActual;  // colegio destino de esa visita
    private String fechaReserva;   // fecha de la visita (dd/MM)
}

package com.seguimientopromotor.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Par etiqueta/valor listo para alimentar un gráfico o una tabla agregada
 * (p.ej. visitas por distrito, alumnos por nivel de interés).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConteoDto {
    private String etiqueta;
    private long valor;
}

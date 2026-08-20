package com.seguimientopromotor.dto.response;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AlertasDto {
    /** Promotores activos sin ningún registro GPS (crítico). */
    private long sinUbicacion;
    /** Visitas realizadas sin foto de evidencia, pendientes de verificar (pendiente). */
    private long sinEvidencia;
    /** Visitas pendientes cuya fecha/hora programada ya pasó (revisar). */
    private long retrasos;
    /** Promotores cuya señal GPS está cortada o inactiva (aviso). */
    private long gpsDesactivado;
}

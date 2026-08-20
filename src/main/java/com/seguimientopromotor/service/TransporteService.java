package com.seguimientopromotor.service;

import com.seguimientopromotor.dto.request.TransporteRequest;
import com.seguimientopromotor.dto.response.TransporteDto;
import com.seguimientopromotor.dto.response.TransporteStatsDto;
import com.seguimientopromotor.model.Transporte;

import java.util.List;

public interface TransporteService {
    List<TransporteDto> findAll();
    TransporteStatsDto getStats();
    /** @throws com.seguimientopromotor.exception.PlacaDuplicadaException si la placa ya existe */
    TransporteDto guardar(TransporteRequest request);
    /** Edita los datos del vehículo. @throws PlacaDuplicadaException si la placa choca con otro vehículo */
    TransporteDto actualizar(Long id, TransporteRequest request);
    /** Libera las visitas que lo reservaron y luego elimina el vehículo (sin romper la FK). */
    void deleteById(Long id);
    void cambiarEstado(Long id, Transporte.EstadoTransporte nuevoEstado);
    /** true si el vehículo tiene al menos una visita PENDIENTE que lo reservó. */
    boolean tieneReservaActiva(Long id);
}

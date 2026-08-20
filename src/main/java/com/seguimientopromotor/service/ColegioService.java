package com.seguimientopromotor.service;

import com.seguimientopromotor.dto.request.ColegioRequest;
import com.seguimientopromotor.dto.response.ColegioDto;
import com.seguimientopromotor.dto.response.ColegioMapaDto;
import com.seguimientopromotor.model.Colegio;

import java.util.List;

public interface ColegioService {
    List<ColegioDto> findAll();
    List<ColegioDto> findByEstado(Colegio.EstadoColegio estado);

    /** Colegios con su actividad comercial derivada (visitas, alumnos) para el mapa de cobertura. */
    List<ColegioMapaDto> findAllParaMapa();
    ColegioDto guardar(ColegioRequest request);
    ColegioDto actualizar(Long id, ColegioRequest request);
    void cambiarEstado(Long id, Colegio.EstadoColegio nuevoEstado);
    void deleteById(Long id);
}

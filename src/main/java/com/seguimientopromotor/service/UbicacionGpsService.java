package com.seguimientopromotor.service;

import com.seguimientopromotor.dto.response.SeguimientoPromotorDto;
import com.seguimientopromotor.dto.response.UbicacionGpsDto;

import java.util.List;

public interface UbicacionGpsService {

    /** Última ubicación conocida de cada promotor, con estado derivado de su frescura. */
    List<UbicacionGpsDto> findAll();

    /**
     * Roster de seguimiento: TODOS los promotores activos (desde la entidad Usuario),
     * con su última ubicación si existe. Los que nunca reportaron aparecen como
     * "sin ubicación" (coordenadas null, estado INACTIVO) para que un usuario recién
     * creado figure de inmediato en el mapa de cobertura.
     */
    List<SeguimientoPromotorDto> findSeguimientoPromotores();

    /**
     * Estado de seguimiento de UN promotor (por email): su propio pin y estado para
     * que se vea a sí mismo en el dashboard. null si el email no es de un promotor.
     */
    SeguimientoPromotorDto findDePromotor(String email);

    /** Promotores con reporte en los últimos 15 minutos (activos en campo ahora). */
    long countActivosEnCampo();

    /**
     * Reporte real desde el navegador del promotor (Geolocation API).
     * Upsert: actualiza su fila de ubicación o la crea si es el primer reporte.
     * @return true si se registró; false si el usuario no es promotor o las coordenadas son inválidas.
     */
    boolean registrarUbicacion(String email, double lat, double lng);

    /**
     * Sincroniza el estadoSenal persistido con el estado derivado de la frescura
     * del último reporte. Lo ejecuta el scheduler cada 5 minutos para que las
     * consultas por estado (countByEstadoSenal, etc.) no queden desactualizadas.
     */
    void refrescarEstadosSenal();
}

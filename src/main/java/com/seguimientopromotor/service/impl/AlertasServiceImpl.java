package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.response.AlertasDto;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.repository.UbicacionGpsRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.AlertasService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
public class AlertasServiceImpl implements AlertasService {

    private final UsuarioRepository usuarioRepository;
    private final VisitaRepository visitaRepository;
    private final UbicacionGpsRepository ubicacionGpsRepository;

    public AlertasServiceImpl(UsuarioRepository usuarioRepository,
                              VisitaRepository visitaRepository,
                              UbicacionGpsRepository ubicacionGpsRepository) {
        this.usuarioRepository = usuarioRepository;
        this.visitaRepository = visitaRepository;
        this.ubicacionGpsRepository = ubicacionGpsRepository;
    }

    @Override
    public AlertasDto getAlertas() {
        long sinUbicacion = usuarioRepository.countPromotoresSinUbicacion(Usuario.EstadoUsuario.ACTIVO);

        long sinEvidencia = visitaRepository.countByEstadoSinEvidencia(Visita.EstadoVisita.REALIZADA);

        long retrasos = visitaRepository.countVencidas(
                Visita.EstadoVisita.PENDIENTE, LocalDate.now(), LocalTime.now());

        // Derivado de la frescura del reporte: más de 1 h sin reportar = GPS caído
        long gpsDesactivado = ubicacionGpsRepository.countByFechaHoraBefore(
                LocalDateTime.now().minusMinutes(60));

        return new AlertasDto(sinUbicacion, sinEvidencia, retrasos, gpsDesactivado);
    }
}

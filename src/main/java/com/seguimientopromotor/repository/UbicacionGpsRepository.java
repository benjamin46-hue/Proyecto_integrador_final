package com.seguimientopromotor.repository;

import com.seguimientopromotor.model.UbicacionGps;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface UbicacionGpsRepository extends JpaRepository<UbicacionGps, Long> {
    List<UbicacionGps> findByEstadoSenal(UbicacionGps.EstadoSenal estadoSenal);
    Optional<UbicacionGps> findTopByUsuarioIdOrderByFechaHoraDesc(Long usuarioId);
    List<UbicacionGps> findByUsuarioIdOrderByFechaHoraDesc(Long usuarioId);
    long countByEstadoSenalIn(Collection<UbicacionGps.EstadoSenal> estados);
    long countByEstadoSenal(UbicacionGps.EstadoSenal estado);

    // Una fila por promotor: el reporte del navegador actualiza siempre la más reciente
    Optional<UbicacionGps> findFirstByUsuario_EmailOrderByFechaHoraDesc(String email);

    // El estado real se deriva de la frescura del reporte, no del valor guardado
    long countByFechaHoraAfter(LocalDateTime limite);
    long countByFechaHoraBefore(LocalDateTime limite);
}

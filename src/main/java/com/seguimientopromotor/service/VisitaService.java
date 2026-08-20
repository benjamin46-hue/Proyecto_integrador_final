package com.seguimientopromotor.service;

import com.seguimientopromotor.dto.request.VisitaRequest;
import com.seguimientopromotor.dto.response.VisitaDto;
import com.seguimientopromotor.model.Visita;
import org.springframework.data.domain.Sort;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

public interface VisitaService {
    List<VisitaDto> findAll();
    List<VisitaDto> findAll(Sort sort);
    List<VisitaDto> findTop3Recent();
    long countByEstado(Visita.EstadoVisita estado);
    /** Visitas en un estado programadas para una fecha concreta (p.ej. hoy). */
    long countByEstadoAndFecha(Visita.EstadoVisita estado, LocalDate fecha);
    /** Igual que el anterior, pero acotado a un promotor (por email). */
    long countByEstadoAndPromotorAndFecha(Visita.EstadoVisita estado, String email, LocalDate fecha);
    VisitaDto guardar(VisitaRequest request);

    /** PENDIENTE → REALIZADA; guarda la foto de evidencia si se adjuntó y libera el transporte. */
    void completarVisita(Long visitaId, MultipartFile evidencia);
    /** Adjunta (o reemplaza) la foto de evidencia de una visita ya realizada. */
    void subirEvidencia(Long visitaId, MultipartFile evidencia);
    /** PENDIENTE → CANCELADA; también libera el transporte. */
    void cancelarVisita(Long visitaId);
    /**
     * REALIZADA → VERIFICADA; el supervisor valida la evidencia.
     * @return false si la visita no tiene evidencia (no se puede verificar sin foto).
     */
    boolean verificarVisita(Long visitaId);
    VisitaDto actualizar(Long id, VisitaRequest request);

    // Métodos filtrados por promotor — identifica por email del usuario autenticado
    List<VisitaDto> findByPromotor(String email, Sort sort);
    long countByEstadoAndPromotor(Visita.EstadoVisita estado, String email);
    List<VisitaDto> findTop3RecentByPromotor(String email);

    /** ¿La visita está asignada a este promotor? (control de acceso a sus acciones). */
    boolean perteneceA(Long visitaId, String email);
}

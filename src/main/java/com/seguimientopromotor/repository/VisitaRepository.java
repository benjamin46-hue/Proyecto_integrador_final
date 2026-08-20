package com.seguimientopromotor.repository;

import com.seguimientopromotor.model.Visita;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface VisitaRepository extends JpaRepository<Visita, Long> {
    List<Visita> findByFechaProgramada(LocalDate fecha);
    List<Visita> findByEstado(Visita.EstadoVisita estado);
    long countByEstado(Visita.EstadoVisita estado);

    // Conteos acotados a una fecha (dashboard "visitas de hoy")
    long countByEstadoAndFechaProgramada(Visita.EstadoVisita estado, LocalDate fecha);
    long countByEstadoAndEmpleado_EmailAndFechaProgramada(
            Visita.EstadoVisita estado, String email, LocalDate fecha);
    List<Visita> findTop3ByOrderByFechaProgramadaDesc();

    // Filtros por promotor a través de la relación (empleado.email)
    List<Visita> findByEmpleado_Email(String email, Sort sort);
    long countByEstadoAndEmpleado_Email(Visita.EstadoVisita estado, String email);
    List<Visita> findTop3ByEmpleado_EmailOrderByFechaProgramadaDesc(String email);

    // Reserva de transporte por fecha: ¿el vehículo ya tiene visita pendiente ese día?
    boolean existsByTransporte_IdAndFechaProgramadaAndEstado(
            Long transporteId, LocalDate fecha, Visita.EstadoVisita estado);

    // Conflicto de agenda: ¿el promotor ya tiene visita pendiente a esa fecha y hora?
    boolean existsByEmpleado_IdAndFechaProgramadaAndHoraEstimadaAndEstado(
            Long empleadoId, LocalDate fecha, LocalTime hora, Visita.EstadoVisita estado);

    // Búsqueda global
    List<Visita> findTop20ByColegioDestinoContainingIgnoreCaseOrderByFechaProgramadaDesc(String q);

    // Próxima visita pendiente de un vehículo (para derivar "asignado a" y destino)
    Optional<Visita> findFirstByTransporte_IdAndEstadoOrderByFechaProgramadaAscHoraEstimadaAsc(
            Long transporteId, Visita.EstadoVisita estado);

    // ¿Cuántas visitas en un estado tienen reservado este vehículo? (control de borrado)
    long countByTransporte_IdAndEstado(Long transporteId, Visita.EstadoVisita estado);

    // Conteo real de visitas por promotor (relación Usuario ← Visita.empleado)
    long countByEmpleado_Id(Long empleadoId);
    long countByEmpleado_IdAndEstadoIn(Long empleadoId, Collection<Visita.EstadoVisita> estados);

    // Antes de eliminar un vehículo se sueltan todas las visitas que lo referencian,
    // evitando la violación de clave foránea (transporte_id) al borrarlo.
    @Modifying
    @Query("update Visita v set v.transporte = null where v.transporte.id = :transporteId")
    void desvincularTransporte(@Param("transporteId") Long transporteId);

    // ===== Alertas del dashboard =====

    /** Visitas en el estado dado sin foto de evidencia (p.ej. realizadas sin comprobar). */
    @Query("""
           select count(v) from Visita v
           where v.estado = :estado
             and (v.evidenciaFoto is null or trim(v.evidenciaFoto) = '')
           """)
    long countByEstadoSinEvidencia(@Param("estado") Visita.EstadoVisita estado);

    /** Visitas pendientes cuya fecha/hora programada ya pasó (retrasos). */
    @Query("""
           select count(v) from Visita v
           where v.estado = :estado
             and (v.fechaProgramada < :fecha
                  or (v.fechaProgramada = :fecha and v.horaEstimada < :hora))
           """)
    long countVencidas(@Param("estado") Visita.EstadoVisita estado,
                       @Param("fecha") LocalDate fecha,
                       @Param("hora") LocalTime hora);

    // ===== Mapa de cobertura: actividad por colegio =====
    // colegioDestino guarda el nombre exacto del colegio; el like cubre el
    // formato legado "Nombre — Distrito" sin capturar nombres más largos.

    /** Visitas pendientes de un colegio, la más próxima primero. */
    @Query("""
           select v from Visita v
           where (v.colegioDestino = :nombre or v.colegioDestino like concat(:nombre, ' —%'))
             and v.estado = :estado
           order by v.fechaProgramada asc, v.horaEstimada asc
           """)
    List<Visita> findPendientesDeColegio(@Param("nombre") String nombre,
                                         @Param("estado") Visita.EstadoVisita estado);

    /** Historial de visitas ejecutadas de un colegio, la más reciente primero. */
    @Query("""
           select v from Visita v
           where (v.colegioDestino = :nombre or v.colegioDestino like concat(:nombre, ' —%'))
             and v.estado in :estados
           order by v.fechaProgramada desc
           """)
    List<Visita> findHistorialDeColegio(@Param("nombre") String nombre,
                                        @Param("estados") Collection<Visita.EstadoVisita> estados);
}

package com.seguimientopromotor.repository;

import com.seguimientopromotor.model.Transporte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TransporteRepository extends JpaRepository<Transporte, Long> {
    List<Transporte> findByEstado(Transporte.EstadoTransporte estado);
    long countByEstado(Transporte.EstadoTransporte estado);
    List<Transporte> findByZonaCoberturaContainingIgnoreCase(String zona);

    Optional<Transporte> findFirstByZonaCoberturaContainingIgnoreCaseAndEstado(
            String zona, Transporte.EstadoTransporte estado
    );

    // Candidatos a reserva: cubren la zona y no están en mantenimiento.
    // La disponibilidad real por fecha se valida contra las visitas pendientes.
    List<Transporte> findByZonaCoberturaContainingIgnoreCaseAndEstadoNot(
            String zona, Transporte.EstadoTransporte estado
    );

    // Todos los vehículos que no están en un estado dado (p.ej. operativos = no en mantenimiento).
    // El match exacto por distrito se hace en Java con DistritosLima.cubre().
    List<Transporte> findByEstadoNot(Transporte.EstadoTransporte estado);

    Optional<Transporte> findByPlacaIgnoreCase(String placa);
}

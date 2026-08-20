package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.request.TransporteRequest;
import com.seguimientopromotor.dto.response.TransporteDto;
import com.seguimientopromotor.dto.response.TransporteStatsDto;
import com.seguimientopromotor.exception.PlacaDuplicadaException;
import com.seguimientopromotor.model.Transporte;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.repository.TransporteRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.TransporteService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class TransporteServiceImpl implements TransporteService {

    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM");

    private final TransporteRepository transporteRepository;
    private final VisitaRepository visitaRepository;

    public TransporteServiceImpl(TransporteRepository transporteRepository,
                                 VisitaRepository visitaRepository) {
        this.transporteRepository = transporteRepository;
        this.visitaRepository = visitaRepository;
    }

    @Override
    public List<TransporteDto> findAll() {
        return transporteRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public TransporteStatsDto getStats() {
        List<Transporte> entities = transporteRepository.findAll();
        List<TransporteDto> dtos = entities.stream().map(this::toDto).toList();
        long disponibles   = entities.stream().filter(t -> t.getEstado() == Transporte.EstadoTransporte.DISPONIBLE).count();
        long enRuta        = entities.stream().filter(t -> t.getEstado() == Transporte.EstadoTransporte.EN_RUTA).count();
        long mantenimiento = entities.stream().filter(t -> t.getEstado() == Transporte.EstadoTransporte.MANTENIMIENTO).count();
        return new TransporteStatsDto(dtos, disponibles, enRuta, mantenimiento);
    }

    @Override
    public TransporteDto guardar(TransporteRequest request) {
        String placa = request.getPlaca() != null ? request.getPlaca().trim().toUpperCase() : "";
        if (transporteRepository.findByPlacaIgnoreCase(placa).isPresent())
            throw new PlacaDuplicadaException(placa);

        Transporte t = new Transporte();
        t.setTipo(request.getTipo());
        t.setPlaca(placa);
        t.setConductor(request.getConductor());
        t.setCapacidad(request.getCapacidad() != null ? request.getCapacidad() : 0);
        t.setZonaCobertura(request.getZonaCobertura());
        t.setEstado(Transporte.EstadoTransporte.DISPONIBLE);
        return toDto(transporteRepository.save(t));
    }

    @Override
    public TransporteDto actualizar(Long id, TransporteRequest request) {
        Transporte t = transporteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Vehículo no encontrado: " + id));

        String placa = request.getPlaca() != null ? request.getPlaca().trim().toUpperCase() : "";
        // La placa puede repetir la del propio vehículo, pero no la de otro
        transporteRepository.findByPlacaIgnoreCase(placa)
                .filter(otro -> !otro.getId().equals(id))
                .ifPresent(otro -> { throw new PlacaDuplicadaException(placa); });

        t.setTipo(request.getTipo());
        t.setPlaca(placa);
        t.setConductor(request.getConductor());
        t.setCapacidad(request.getCapacidad() != null ? request.getCapacidad() : 0);
        t.setZonaCobertura(request.getZonaCobertura());
        return toDto(transporteRepository.save(t));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        // Soltar primero las visitas que reservaron este vehículo: de lo contrario
        // la FK transporte_id impide el borrado y se cae con un 500.
        visitaRepository.desvincularTransporte(id);
        transporteRepository.deleteById(id);
    }

    @Override
    public void cambiarEstado(Long id, Transporte.EstadoTransporte nuevoEstado) {
        transporteRepository.findById(id).ifPresent(t -> {
            t.setEstado(nuevoEstado);
            transporteRepository.save(t);
        });
    }

    @Override
    public boolean tieneReservaActiva(Long id) {
        return visitaRepository.countByTransporte_IdAndEstado(
                id, Visita.EstadoVisita.PENDIENTE) > 0;
    }

    /**
     * "Asignado a" y destino no se guardan en el vehículo: se derivan de la
     * próxima visita PENDIENTE que lo reservó (transporte ← visita → empleado).
     */
    private TransporteDto toDto(Transporte t) {
        TransporteDto dto = new TransporteDto();
        dto.setId(t.getId());
        dto.setTipo(t.getTipo());
        dto.setPlaca(t.getPlaca());
        dto.setConductor(t.getConductor());
        dto.setCapacidad(t.getCapacidad());
        dto.setZonaCobertura(t.getZonaCobertura());
        dto.setDistritos(partirDistritos(t.getZonaCobertura()));
        dto.setEstado(t.getEstado());

        visitaRepository.findFirstByTransporte_IdAndEstadoOrderByFechaProgramadaAscHoraEstimadaAsc(
                t.getId(), Visita.EstadoVisita.PENDIENTE
        ).ifPresent(v -> {
            dto.setAsignadoA(v.getEmpleado() != null ? v.getEmpleado().getNombre() : null);
            dto.setDestinoActual(v.getColegioDestino());
            dto.setFechaReserva(v.getFechaProgramada() != null ? v.getFechaProgramada().format(FECHA_CORTA) : null);
        });
        return dto;
    }

    /** Parte la zona de cobertura ("A - B - C") en distritos individuales para los chips. */
    private List<String> partirDistritos(String zonaCobertura) {
        if (zonaCobertura == null || zonaCobertura.isBlank()) return List.of();
        return java.util.Arrays.stream(zonaCobertura.split(" - "))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}

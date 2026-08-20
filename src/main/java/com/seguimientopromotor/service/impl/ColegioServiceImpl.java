package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.request.ColegioRequest;
import com.seguimientopromotor.dto.response.ColegioDto;
import com.seguimientopromotor.dto.response.ColegioMapaDto;
import com.seguimientopromotor.model.Colegio;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.repository.AlumnoRepository;
import com.seguimientopromotor.repository.ColegioRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.ColegioService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ColegioServiceImpl implements ColegioService {

    private static final DateTimeFormatter FECHA_CORTA = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FECHA_LARGA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA        = DateTimeFormatter.ofPattern("HH:mm");

    /** Una visita dentro de este margen cuenta como cobertura "reciente". */
    private static final int DIAS_COBERTURA = 30;

    private final ColegioRepository colegioRepository;
    private final VisitaRepository visitaRepository;
    private final AlumnoRepository alumnoRepository;

    public ColegioServiceImpl(ColegioRepository colegioRepository,
                              VisitaRepository visitaRepository,
                              AlumnoRepository alumnoRepository) {
        this.colegioRepository = colegioRepository;
        this.visitaRepository = visitaRepository;
        this.alumnoRepository = alumnoRepository;
    }

    @Override
    public List<ColegioDto> findAll() {
        return colegioRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public List<ColegioDto> findByEstado(Colegio.EstadoColegio estado) {
        return colegioRepository.findByEstado(estado).stream().map(this::toDto).toList();
    }

    @Override
    public List<ColegioMapaDto> findAllParaMapa() {
        return colegioRepository.findAll().stream().map(this::toMapaDto).toList();
    }

    @Override
    public ColegioDto guardar(ColegioRequest request) {
        Colegio c = new Colegio();
        aplicarRequest(c, request);
        c.setEstado(Colegio.EstadoColegio.ACTIVO);
        return toDto(colegioRepository.save(c));
    }

    @Override
    public ColegioDto actualizar(Long id, ColegioRequest request) {
        Colegio c = colegioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Institución no encontrada: " + id));
        aplicarRequest(c, request);
        return toDto(colegioRepository.save(c));
    }

    @Override
    public void cambiarEstado(Long id, Colegio.EstadoColegio nuevoEstado) {
        colegioRepository.findById(id).ifPresent(c -> {
            c.setEstado(nuevoEstado);
            colegioRepository.save(c);
        });
    }

    @Override
    public void deleteById(Long id) {
        colegioRepository.deleteById(id);
    }

    private void aplicarRequest(Colegio c, ColegioRequest request) {
        c.setNombre(request.getNombre());
        c.setDireccion(request.getDireccion());
        c.setDistrito(request.getDistrito());
        c.setNombreContacto(request.getNombreContacto());
        c.setTelefono(request.getTelefono());
        c.setLatitud(request.getLatitud());
        c.setLongitud(request.getLongitud());
    }

    private ColegioDto toDto(Colegio c) {
        return new ColegioDto(c.getId(), c.getNombre(), c.getDireccion(),
                c.getDistrito(), c.getNombreContacto(), c.getTelefono(),
                c.getLatitud(), c.getLongitud(), c.getEstado());
    }

    /** Cruza el colegio con sus visitas y alumnos para clasificar su actividad en el mapa. */
    private ColegioMapaDto toMapaDto(Colegio c) {
        List<Visita> pendientes = visitaRepository.findPendientesDeColegio(
                c.getNombre(), Visita.EstadoVisita.PENDIENTE);
        List<Visita> historial = visitaRepository.findHistorialDeColegio(
                c.getNombre(), List.of(Visita.EstadoVisita.REALIZADA, Visita.EstadoVisita.VERIFICADA));
        long alumnos = alumnoRepository.countByColegioNombre(c.getNombre());

        String proxima = null;
        if (!pendientes.isEmpty()) {
            Visita v = pendientes.get(0);
            String fecha = v.getFechaProgramada() != null ? v.getFechaProgramada().format(FECHA_CORTA) : "—";
            String hora  = v.getHoraEstimada() != null ? " " + v.getHoraEstimada().format(HORA) : "";
            String quien = v.getEmpleado() != null ? " · " + v.getEmpleado().getNombre() : "";
            proxima = fecha + hora + quien;
        }

        String ultima = null;
        LocalDate fechaUltima = null;
        if (!historial.isEmpty() && historial.get(0).getFechaProgramada() != null) {
            fechaUltima = historial.get(0).getFechaProgramada();
            ultima = fechaUltima.format(FECHA_LARGA);
        }

        String actividad;
        if (c.getEstado() == Colegio.EstadoColegio.INACTIVO) {
            actividad = "INACTIVO";
        } else if (!pendientes.isEmpty()) {
            actividad = "PROGRAMADA";
        } else if (fechaUltima != null && !fechaUltima.isBefore(LocalDate.now().minusDays(DIAS_COBERTURA))) {
            actividad = "RECIENTE";
        } else if (fechaUltima != null) {
            actividad = "ANTIGUA";
        } else {
            actividad = "NUNCA";
        }

        return new ColegioMapaDto(c.getId(), c.getNombre(), c.getDireccion(), c.getDistrito(),
                c.getNombreContacto(), c.getTelefono(), c.getLatitud(), c.getLongitud(),
                c.getEstado() != null ? c.getEstado().name() : "ACTIVO",
                actividad, proxima, ultima, alumnos, historial.size());
    }
}

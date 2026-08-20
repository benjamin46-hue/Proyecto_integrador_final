package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.request.VisitaRequest;
import com.seguimientopromotor.dto.response.VisitaDto;
import com.seguimientopromotor.exception.FechaInvalidaException;
import com.seguimientopromotor.exception.VisitaConflictoException;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.model.Colegio;
import com.seguimientopromotor.model.Transporte;
import com.seguimientopromotor.repository.ColegioRepository;
import com.seguimientopromotor.repository.TransporteRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.FileStorageService;
import com.seguimientopromotor.service.NotificacionService;
import com.seguimientopromotor.service.VisitaService;
import com.seguimientopromotor.util.DistritosLima;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Service
public class VisitaServiceImpl implements VisitaService {

    private final VisitaRepository visitaRepository;
    private final ColegioRepository colegioRepository;
    private final TransporteRepository transporteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FileStorageService fileStorageService;
    private final NotificacionService notificacionService;
    private static final Logger logger = LoggerFactory.getLogger(VisitaServiceImpl.class); // ← aquí

    public VisitaServiceImpl(VisitaRepository visitaRepository,
            ColegioRepository colegioRepository,
            TransporteRepository transporteRepository,
            UsuarioRepository usuarioRepository,
            FileStorageService fileStorageService,
            NotificacionService notificacionService) {
        this.visitaRepository = visitaRepository;
        this.colegioRepository = colegioRepository;
        this.transporteRepository = transporteRepository;
        this.usuarioRepository = usuarioRepository;
        this.fileStorageService = fileStorageService;
        this.notificacionService = notificacionService;
    }

    @Override
    public List<VisitaDto> findAll() {
        return visitaRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public List<VisitaDto> findAll(Sort sort) {
        return visitaRepository.findAll(sort).stream().map(this::toDto).toList();
    }

    @Override
    public List<VisitaDto> findTop3Recent() {
        return visitaRepository.findTop3ByOrderByFechaProgramadaDesc().stream().map(this::toDto).toList();
    }

    @Override
    public long countByEstado(Visita.EstadoVisita estado) {
        return visitaRepository.countByEstado(estado);
    }

    @Override
    public long countByEstadoAndFecha(Visita.EstadoVisita estado, LocalDate fecha) {
        return visitaRepository.countByEstadoAndFechaProgramada(estado, fecha);
    }

    @Override
    public long countByEstadoAndPromotorAndFecha(Visita.EstadoVisita estado, String email, LocalDate fecha) {
        return visitaRepository.countByEstadoAndEmpleado_EmailAndFechaProgramada(estado, email, fecha);
    }

    @Override
    public VisitaDto guardar(VisitaRequest request) {
        // Una visita nueva no puede programarse en el pasado
        logger.info("Guardando nueva visita para colegio: {}", request.getColegioDestino()); // ← INFO

        if (request.getFechaProgramada() != null && request.getFechaProgramada().isBefore(LocalDate.now()))
            throw new FechaInvalidaException();

        Usuario empleado = resolverEmpleado(request);

        // Conflicto de agenda: mismo promotor, misma fecha y hora, visita pendiente
        if (empleado != null && visitaRepository.existsByEmpleado_IdAndFechaProgramadaAndHoraEstimadaAndEstado(
                empleado.getId(), request.getFechaProgramada(), request.getHoraEstimada(),
                Visita.EstadoVisita.PENDIENTE))
            throw new VisitaConflictoException(empleado.getNombre());

        Visita v = new Visita();
        v.setFechaProgramada(request.getFechaProgramada());
        v.setHoraEstimada(request.getHoraEstimada());
        v.setTipoVisita(request.getTipoVisita());
        v.setColegioDestino(request.getColegioDestino());
        v.setInstrucciones(request.getInstrucciones());
        v.setPrioridad(request.getPrioridad());
        v.setEmpleado(empleado);
        v.setEstado(Visita.EstadoVisita.PENDIENTE);
        if (empleado != null) {
            empleado.setVisitas(empleado.getVisitas() + 1);
            usuarioRepository.save(empleado);
        }

        asignarTransporte(v, request);
        VisitaDto dto = toDto(visitaRepository.save(v));

        String quien = empleado != null ? empleado.getNombre() : "Sin asignar";
        notificacionService.notificarSupervisores("VISITA", "Nueva visita programada",
                quien + " → " + v.getColegioDestino() + " el " + v.getFechaProgramada(),
                "/registro-visitas");
        if (empleado != null)
            notificacionService.notificarUsuario(empleado.getEmail(), "VISITA", "Visita asignada",
                    "Tienes una visita a " + v.getColegioDestino() + " el " + v.getFechaProgramada(),
                    "/registro-visitas");
        return dto;
    }

    @Override
    public void completarVisita(Long visitaId, MultipartFile evidencia) {
        visitaRepository.findById(visitaId).ifPresent(v -> {
            if (v.getEstado() != Visita.EstadoVisita.PENDIENTE)
                return;
            logger.warn("Visita ID {} no está en estado PENDIENTE", visitaId); // ← agrega

            v.setEstado(Visita.EstadoVisita.REALIZADA);
            String ruta = fileStorageService.guardarEvidencia(evidencia);
            if (ruta != null)
                v.setEvidenciaFoto(ruta);
            visitaRepository.save(v);
            liberarTransporte(v);
            notificacionService.notificarSupervisores("VISITA", "Visita completada",
                    nombreEmpleado(v) + " completó la visita a " + v.getColegioDestino(),
                    "/registro-visitas");
        });
    }

    @Override
    public void subirEvidencia(Long visitaId, MultipartFile evidencia) {
        visitaRepository.findById(visitaId).ifPresent(v -> {
            // Solo tiene sentido adjuntar evidencia a una visita ya ejecutada
            if (v.getEstado() != Visita.EstadoVisita.REALIZADA
                    && v.getEstado() != Visita.EstadoVisita.VERIFICADA)
                return;
            String ruta = fileStorageService.guardarEvidencia(evidencia);
            if (ruta != null) {
                v.setEvidenciaFoto(ruta);
                visitaRepository.save(v);
                notificacionService.notificarSupervisores("EVIDENCIA", "Evidencia subida",
                        nombreEmpleado(v) + " subió evidencia de " + v.getColegioDestino(),
                        "/registro-visitas");
            }
        });
    }

    @Override
    public void cancelarVisita(Long visitaId) {
        visitaRepository.findById(visitaId).ifPresent(v -> {
             logger.warn("Cancelando visita ID: {}", visitaId);
            if (v.getEstado() != Visita.EstadoVisita.PENDIENTE)
                return;
            v.setEstado(Visita.EstadoVisita.CANCELADA);
            visitaRepository.save(v);
            liberarTransporte(v);
            notificacionService.notificarSupervisores("VISITA", "Visita cancelada",
                    v.getColegioDestino() + " (" + v.getFechaProgramada() + ") — " + nombreEmpleado(v),
                    "/registro-visitas");
        });
    }

    @Override
    public boolean verificarVisita(Long visitaId) {
        return visitaRepository.findById(visitaId).map(v -> {
            if (v.getEstado() != Visita.EstadoVisita.REALIZADA)
                return false;
            if (v.getEvidenciaFoto() == null || v.getEvidenciaFoto().isBlank())
                return false;
            v.setEstado(Visita.EstadoVisita.VERIFICADA);
            visitaRepository.save(v);
            logger.info("Visita ID {} verificada exitosamente por supervisor", visitaId); // ← agrega
            if (v.getEmpleado() != null)
                notificacionService.notificarUsuario(v.getEmpleado().getEmail(), "VISITA",
                        "Visita verificada",
                        "Tu visita a " + v.getColegioDestino() + " fue aprobada por el supervisor",
                        "/registro-visitas");
            return true;
        }).orElse(false);
    }

    private String nombreEmpleado(Visita v) {
        return v.getEmpleado() != null ? v.getEmpleado().getNombre() : "Sin asignar";
    }

    /**
     * Libera el vehículo al cerrar la visita (completada o cancelada).
     * Solo vuelve a DISPONIBLE si estaba EN_RUTA y ninguna otra visita
     * pendiente de HOY lo tiene reservado.
     */
    private void liberarTransporte(Visita v) {
        Transporte t = v.getTransporte();
        if (t == null || t.getEstado() != Transporte.EstadoTransporte.EN_RUTA)
            return;

        boolean ocupadoHoy = visitaRepository.existsByTransporte_IdAndFechaProgramadaAndEstado(
                t.getId(), LocalDate.now(), Visita.EstadoVisita.PENDIENTE);
        if (!ocupadoHoy) {
            t.setEstado(Transporte.EstadoTransporte.DISPONIBLE);
            transporteRepository.save(t);
        }
    }

    @Override
    public VisitaDto actualizar(Long id, VisitaRequest request) {
        return visitaRepository.findById(id).map(v -> {
            boolean cambioDestino = !java.util.Objects.equals(v.getColegioDestino(), request.getColegioDestino())
                    || !java.util.Objects.equals(v.getFechaProgramada(), request.getFechaProgramada());
            v.setFechaProgramada(request.getFechaProgramada());
            v.setHoraEstimada(request.getHoraEstimada());
            v.setTipoVisita(request.getTipoVisita());
            v.setColegioDestino(request.getColegioDestino());
            v.setInstrucciones(request.getInstrucciones());
            v.setPrioridad(request.getPrioridad());

            // Reasignación de transporte: una visita pendiente sin vehículo (p.ej. cuando
            // se creó no había cobertura para ese distrito) vuelve a intentar la reserva;
            // si cambió el colegio o la fecha, se libera el vehículo viejo y se busca otro.
            if (v.getEstado() == Visita.EstadoVisita.PENDIENTE) {
                if (v.getTransporte() != null && cambioDestino) {
                    Transporte viejo = v.getTransporte();
                    v.setTransporte(null);
                    visitaRepository.save(v); // persistir antes de evaluar si el viejo queda libre
                    if (viejo.getEstado() == Transporte.EstadoTransporte.EN_RUTA
                            && !visitaRepository.existsByTransporte_IdAndFechaProgramadaAndEstado(
                                    viejo.getId(), LocalDate.now(), Visita.EstadoVisita.PENDIENTE)) {
                        viejo.setEstado(Transporte.EstadoTransporte.DISPONIBLE);
                        transporteRepository.save(viejo);
                    }
                }
                if (v.getTransporte() == null)
                    asignarTransporte(v, request);
            }
            return toDto(visitaRepository.save(v));
        }).orElseThrow(() -> new RuntimeException("Visita no encontrada: " + id));
    }

    @Override
    public List<VisitaDto> findByPromotor(String email, Sort sort) {
        return visitaRepository.findByEmpleado_Email(email, sort).stream().map(this::toDto).toList();
    }

    @Override
    public long countByEstadoAndPromotor(Visita.EstadoVisita estado, String email) {
        return visitaRepository.countByEstadoAndEmpleado_Email(estado, email);
    }

    @Override
    public List<VisitaDto> findTop3RecentByPromotor(String email) {
        return visitaRepository.findTop3ByEmpleado_EmailOrderByFechaProgramadaDesc(email)
                .stream().map(this::toDto).toList();
    }

    @Override
    public boolean perteneceA(Long visitaId, String email) {
        if (email == null)
            return false;
        return visitaRepository.findById(visitaId)
                .map(v -> v.getEmpleado() != null && email.equalsIgnoreCase(v.getEmpleado().getEmail()))
                .orElse(false);
    }

    /**
     * Resuelve la entidad Usuario del promotor asignado:
     * primero por id (lo que envía el formulario), como respaldo por nombre.
     */
    private Usuario resolverEmpleado(VisitaRequest request) {
        if (request.getEmpleadoId() != null && !request.getEmpleadoId().isBlank()) {
            try {
                Long usuarioId = Long.parseLong(request.getEmpleadoId().trim());
                Usuario u = usuarioRepository.findById(usuarioId).orElse(null);
                if (u != null)
                    return u;
            } catch (NumberFormatException ignored) {
                /* puede llegar un código tipo E30001 */ }
        }
        if (request.getEmpleadoNombre() != null && !request.getEmpleadoNombre().isBlank())
            return usuarioRepository.findFirstByNombre(request.getEmpleadoNombre().trim()).orElse(null);
        return null;
    }

    /**
     * Reserva de transporte para la visita:
     * 1. El distrito del colegio destino define la zona requerida.
     * 2. Candidatos: vehículos operativos (no en MANTENIMIENTO) cuya cobertura
     * INCLUYE EXACTAMENTE ese distrito (DistritosLima.cubre, no substring).
     * 3. Un candidato queda descartado si ya tiene otra visita PENDIENTE
     * el mismo día (un vehículo puede servir fechas distintas).
     * 4. El estado EN_RUTA solo se marca si la visita es HOY; para fechas
     * futuras el vehículo sigue DISPONIBLE y la reserva vive en la visita.
     */
    private void asignarTransporte(Visita v, VisitaRequest request) {
         logger.debug("Buscando transporte para: {}", request.getColegioDestino());
        String colegioNombre = extraerNombreColegio(request.getColegioDestino());
        if (colegioNombre == null || v.getFechaProgramada() == null)
            return;

        colegioRepository.findByNombre(colegioNombre).ifPresent(colegio -> {
            String distrito = colegio.getDistrito();
            List<Transporte> candidatos = transporteRepository
                    .findByEstadoNot(Transporte.EstadoTransporte.MANTENIMIENTO);

            candidatos.stream()
                    .filter(t -> DistritosLima.cubre(t.getZonaCobertura(), distrito))
                    .filter(t -> !visitaRepository.existsByTransporte_IdAndFechaProgramadaAndEstado(
                            t.getId(), v.getFechaProgramada(), Visita.EstadoVisita.PENDIENTE))
                    .findFirst()
                    .ifPresent(t -> {
                        v.setTransporte(t);
                        if (v.getFechaProgramada().equals(LocalDate.now())) {
                            t.setEstado(Transporte.EstadoTransporte.EN_RUTA);
                            transporteRepository.save(t);
                        }
                    });
        });
    }

    private String extraerNombreColegio(String colegioDestino) {
        if (colegioDestino == null)
            return null;
        String s = colegioDestino.trim();
        if (s.isBlank())
            return null;
        // Esperado: "Nombre — Distrito" (con guion largo). Si no existe separador,
        // usamos todo.
        String[] parts = s.split("—", 2);
        if (parts.length > 0) {
            String name = parts[0].trim();
            return name.isBlank() ? null : name;
        }
        return null;
    }

    private VisitaDto toDto(Visita v) {
        // El DTO sigue exponiendo nombre/id como String para no romper las vistas
        String nombre = v.getEmpleado() != null ? v.getEmpleado().getNombre() : null;
        String codigo = v.getEmpleado() != null ? v.getEmpleado().getCodigo() : null;
        Long transporteId = v.getTransporte() != null ? v.getTransporte().getId() : null;
        String transportePlaca = v.getTransporte() != null ? v.getTransporte().getPlaca() : null;
        return new VisitaDto(v.getId(), v.getFechaProgramada(), v.getHoraEstimada(),
                v.getTipoVisita(), v.getColegioDestino(), v.getInstrucciones(),
                v.getPrioridad(), nombre, codigo,
                v.getEstado(), v.getEvidenciaFoto(), transporteId, transportePlaca);
    }

}

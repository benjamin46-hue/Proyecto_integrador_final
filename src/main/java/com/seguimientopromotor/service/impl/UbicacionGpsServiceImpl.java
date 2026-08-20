package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.response.SeguimientoPromotorDto;
import com.seguimientopromotor.dto.response.UbicacionGpsDto;
import com.seguimientopromotor.model.UbicacionGps;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.repository.UbicacionGpsRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.service.UbicacionGpsService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UbicacionGpsServiceImpl implements UbicacionGpsService {

    // Umbrales de frescura del reporte GPS (minutos)
    private static final long MIN_EN_CAMPO = 15;       // activo ahora
    private static final long MIN_RETRASO  = 60;       // dejó de reportar hace poco
    private static final long MIN_SIN_GPS  = 8 * 60;   // señal perdida hace horas

    private final UbicacionGpsRepository ubicacionGpsRepository;
    private final UsuarioRepository usuarioRepository;

    public UbicacionGpsServiceImpl(UbicacionGpsRepository ubicacionGpsRepository,
                                   UsuarioRepository usuarioRepository) {
        this.ubicacionGpsRepository = ubicacionGpsRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public List<UbicacionGpsDto> findAll() {
        return ubicacionGpsRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public long countActivosEnCampo() {
        return ubicacionGpsRepository.countByFechaHoraAfter(
                LocalDateTime.now().minusMinutes(MIN_EN_CAMPO));
    }

    @Override
    public List<SeguimientoPromotorDto> findSeguimientoPromotores() {
        // Fuente de verdad: los promotores activos (entidad Usuario), no la tabla GPS.
        return usuarioRepository
                .findByRolIgnoreCaseAndEstadoOrderByNombreAsc("PROMOTOR", Usuario.EstadoUsuario.ACTIVO)
                .stream()
                .map(this::toSeguimientoDto)
                .toList();
    }

    @Override
    public SeguimientoPromotorDto findDePromotor(String email) {
        return usuarioRepository.findByEmail(email)
                .filter(u -> "PROMOTOR".equalsIgnoreCase(u.getRol()))
                .map(this::toSeguimientoDto)
                .orElse(null);
    }

    private SeguimientoPromotorDto toSeguimientoDto(Usuario u) {
        return ubicacionGpsRepository.findTopByUsuarioIdOrderByFechaHoraDesc(u.getId())
                .map(g -> new SeguimientoPromotorDto(
                        u.getNombre(), u.getZona(),
                        g.getLatitud(), g.getLongitud(),
                        derivarEstado(g.getFechaHora()), textoFrescura(g.getFechaHora()), true))
                // Promotor sin ningún reporte GPS: figura en el roster como "sin ubicación"
                .orElseGet(() -> new SeguimientoPromotorDto(
                        u.getNombre(), u.getZona(),
                        null, null,
                        UbicacionGps.EstadoSenal.INACTIVO, "Nunca ha reportado", false));
    }

    @Override
    public boolean registrarUbicacion(String email, double lat, double lng) {
        // Validación defensiva del rango (además del control en el endpoint)
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180) return false;

        Usuario u = usuarioRepository.findByEmail(email).orElse(null);
        // Solo los promotores se rastrean; un supervisor comparte pantalla, no ruta
        if (u == null || !"PROMOTOR".equalsIgnoreCase(u.getRol())) return false;

        UbicacionGps g = ubicacionGpsRepository
                .findFirstByUsuario_EmailOrderByFechaHoraDesc(email)
                .orElseGet(() -> {
                    UbicacionGps nueva = new UbicacionGps();
                    nueva.setUsuario(u);
                    return nueva;
                });
        g.setLatitud(lat);
        g.setLongitud(lng);
        g.setZona(u.getZona());
        g.setFechaHora(LocalDateTime.now());
        g.setEstadoSenal(UbicacionGps.EstadoSenal.EN_CAMPO);
        ubicacionGpsRepository.save(g);
        return true;
    }

    @Override
    @Scheduled(fixedDelay = 300_000, initialDelay = 120_000) // cada 5 min, primera vez a los 2 min
    public void refrescarEstadosSenal() {
        ubicacionGpsRepository.findAll().forEach(u -> {
            UbicacionGps.EstadoSenal derivado = derivarEstado(u.getFechaHora());
            if (derivado != u.getEstadoSenal()) {
                u.setEstadoSenal(derivado);
                ubicacionGpsRepository.save(u);
            }
        });
    }

    private UbicacionGpsDto toDto(UbicacionGps u) {
        String nombre = (u.getUsuario() != null) ? u.getUsuario().getNombre() : "Promotor";
        return new UbicacionGpsDto(u.getId(), nombre, u.getLatitud(), u.getLongitud(),
                u.getZona(), u.getFechaHora(),
                derivarEstado(u.getFechaHora()), textoFrescura(u.getFechaHora()));
    }

    /** El estado mostrado depende de cuándo llegó el último reporte, no de lo guardado. */
    private UbicacionGps.EstadoSenal derivarEstado(LocalDateTime fechaHora) {
        if (fechaHora == null) return UbicacionGps.EstadoSenal.INACTIVO;
        long minutos = Duration.between(fechaHora, LocalDateTime.now()).toMinutes();
        if (minutos < 0) minutos = 0; // reloj adelantado en seed/pruebas
        if (minutos <= MIN_EN_CAMPO) return UbicacionGps.EstadoSenal.EN_CAMPO;
        if (minutos <= MIN_RETRASO)  return UbicacionGps.EstadoSenal.RETRASO;
        if (minutos <= MIN_SIN_GPS)  return UbicacionGps.EstadoSenal.SIN_GPS;
        return UbicacionGps.EstadoSenal.INACTIVO;
    }

    private String textoFrescura(LocalDateTime fechaHora) {
        if (fechaHora == null) return "sin registro";
        long minutos = Duration.between(fechaHora, LocalDateTime.now()).toMinutes();
        if (minutos <= 1)  return "hace un momento";
        if (minutos < 60)  return "hace " + minutos + " min";
        long horas = minutos / 60;
        if (horas < 24)    return "hace " + horas + " h";
        return "hace " + (horas / 24) + " día(s)";
    }
}

package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.model.Notificacion;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.repository.NotificacionRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.service.NotificacionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NotificacionServiceImpl implements NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;

    public NotificacionServiceImpl(NotificacionRepository notificacionRepository,
                                   UsuarioRepository usuarioRepository) {
        this.notificacionRepository = notificacionRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void notificarUsuario(String email, String tipo, String titulo, String mensaje, String url) {
        if (email == null || email.isBlank()) return;
        Notificacion n = new Notificacion();
        n.setDestinatarioEmail(email);
        n.setTipo(tipo);
        n.setTitulo(titulo);
        n.setMensaje(mensaje);
        n.setUrl(url);
        n.setLeida(false);
        n.setFecha(LocalDateTime.now());
        notificacionRepository.save(n);
    }

    @Override
    public void notificarSupervisores(String tipo, String titulo, String mensaje, String url) {
        usuarioRepository.findByEstado(Usuario.EstadoUsuario.ACTIVO).stream()
                .filter(u -> "SUPERVISOR".equalsIgnoreCase(u.getRol()))
                .forEach(u -> notificarUsuario(u.getEmail(), tipo, titulo, mensaje, url));
    }

    @Override
    public List<Map<String, Object>> ultimas(String email) {
        return notificacionRepository.findTop15ByDestinatarioEmailOrderByFechaDesc(email).stream()
                .map(n -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id",      n.getId());
                    m.put("tipo",    n.getTipo() != null ? n.getTipo() : "SISTEMA");
                    m.put("titulo",  n.getTitulo());
                    m.put("mensaje", n.getMensaje());
                    m.put("url",     n.getUrl() != null ? n.getUrl() : "");
                    m.put("leida",   n.isLeida());
                    m.put("hace",    textoFrescura(n.getFecha()));
                    return m;
                })
                .toList();
    }

    @Override
    public long contarNoLeidas(String email) {
        return notificacionRepository.countByDestinatarioEmailAndLeidaFalse(email);
    }

    @Override
    @Transactional
    public void marcarLeidas(String email) {
        notificacionRepository.marcarTodasLeidas(email);
    }

    private String textoFrescura(LocalDateTime fecha) {
        if (fecha == null) return "";
        long minutos = Duration.between(fecha, LocalDateTime.now()).toMinutes();
        if (minutos <= 1)  return "hace un momento";
        if (minutos < 60)  return "hace " + minutos + " min";
        long horas = minutos / 60;
        if (horas < 24)    return "hace " + horas + " h";
        return "hace " + (horas / 24) + " día(s)";
    }
}

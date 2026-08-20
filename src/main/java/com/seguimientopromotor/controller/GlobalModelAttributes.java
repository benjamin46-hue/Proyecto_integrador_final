package com.seguimientopromotor.controller;

import com.seguimientopromotor.dto.response.UsuarioDto;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.service.NotificacionService;
import com.seguimientopromotor.service.UsuarioService;
import com.seguimientopromotor.service.VisitaService;
import com.seguimientopromotor.util.DistritosLima;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

/**
 * Expone el usuario autenticado como "usuarioActual" en todas las vistas
 * (lo usa el topbar de fragments/layout.html).
 */
@ControllerAdvice
public class GlobalModelAttributes {

    private final UsuarioService usuarioService;
    private final VisitaService visitaService;
    private final NotificacionService notificacionService;

    public GlobalModelAttributes(UsuarioService usuarioService, VisitaService visitaService,
                                 NotificacionService notificacionService) {
        this.usuarioService = usuarioService;
        this.visitaService = visitaService;
        this.notificacionService = notificacionService;
    }

    @ModelAttribute("usuarioActual")
    public UsuarioDto usuarioActual(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return null;
        return usuarioService.findByEmail(auth.getName()).orElse(null);
    }

    @ModelAttribute("esSupervisor")
    public boolean esSupervisor(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPERVISOR"));
    }

    @ModelAttribute("visitasPendientes")
    public long visitasPendientes(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return 0;
        boolean supervisor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPERVISOR"));
        if (supervisor)
            return visitaService.countByEstado(Visita.EstadoVisita.PENDIENTE);
        return visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.PENDIENTE, auth.getName());
    }

    @ModelAttribute("notifNoLeidas")
    public long notifNoLeidas(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return 0;
        return notificacionService.contarNoLeidas(auth.getName());
    }

    /** Lista canónica de distritos de Lima, compartida por los formularios de colegio y transporte. */
    @ModelAttribute("distritosLima")
    public List<String> distritosLima() {
        return DistritosLima.TODOS;
    }
}

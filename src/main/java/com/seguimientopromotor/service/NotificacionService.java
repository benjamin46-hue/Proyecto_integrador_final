package com.seguimientopromotor.service;

import java.util.List;
import java.util.Map;

public interface NotificacionService {

    /** Crea una notificación para un usuario concreto (identificado por email). */
    void notificarUsuario(String email, String tipo, String titulo, String mensaje, String url);

    /** Crea una notificación para cada supervisor ACTIVO (fan-out). */
    void notificarSupervisores(String tipo, String titulo, String mensaje, String url);

    /** Últimas 15 notificaciones del usuario, listas para serializar a JSON. */
    List<Map<String, Object>> ultimas(String email);

    long contarNoLeidas(String email);

    void marcarLeidas(String email);
}

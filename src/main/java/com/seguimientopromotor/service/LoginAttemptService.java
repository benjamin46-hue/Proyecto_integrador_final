package com.seguimientopromotor.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Anti fuerza bruta del login: 5 intentos fallidos seguidos bloquean
 * la cuenta 30 segundos. Todo en memoria — se reinicia con la app.
 */
@Service
public class LoginAttemptService {

    private static final int MAX_INTENTOS = 5;
    private static final long BLOQUEO_MS  = 30_000;

    private record Registro(int intentos, long bloqueadoHasta) {}

    private final Map<String, Registro> intentos = new ConcurrentHashMap<>();

    public boolean estaBloqueado(String email) {
        if (email == null) return false;
        Registro r = intentos.get(clave(email));
        return r != null && r.bloqueadoHasta() > System.currentTimeMillis();
    }

    public void registrarFallo(String email) {
    if (email == null) return;
    intentos.compute(clave(email), (k, r) -> {
        int n = (r == null ? 0 : r.intentos()) + 1;
        System.out.println(">>> Intento fallido #" + n + " para: " + email);
        if (n >= MAX_INTENTOS) {
            System.out.println(">>> BLOQUEANDO a: " + email); // ← agrega
            return new Registro(0, System.currentTimeMillis() + BLOQUEO_MS);
        }
        return new Registro(n, 0);
    });
}

    public void registrarExito(String email) {
        if (email != null) intentos.remove(clave(email));
    }

    private String clave(String email) {
        return email.trim().toLowerCase();
    }


    





}

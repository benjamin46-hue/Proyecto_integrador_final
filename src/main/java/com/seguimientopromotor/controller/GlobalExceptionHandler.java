package com.seguimientopromotor.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Errores recuperables que no deben terminar en la página de error genérica:
 * vuelven a la pantalla de origen con un parámetro que la vista traduce a banner.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    /** Foto demasiado pesada (límite en application.properties: 5 MB). */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String archivoMuyGrande(HttpServletRequest request) {
        return "redirect:" + paginaOrigen(request) + "?error=pesoArchivo";
    }

    /** Vuelve a la página desde la que se envió el formulario (sin query previa). */
    private String paginaOrigen(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null || referer.isBlank()) return "/dashboard";
        int query = referer.indexOf('?');
        if (query >= 0) referer = referer.substring(0, query);
        // Quita esquema y host: el redirect debe ser relativo a la app
        int path = referer.indexOf('/', referer.indexOf("//") + 2);
        return path >= 0 ? referer.substring(path) : "/dashboard";
    }
}

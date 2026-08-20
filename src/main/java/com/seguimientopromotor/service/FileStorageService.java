package com.seguimientopromotor.service;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    /**
     * Guarda una foto de evidencia en disco y devuelve la ruta web
     * con la que se puede mostrar (p.ej. /uploads/evidencias/ev-123.jpg).
     */
    String guardarEvidencia(MultipartFile archivo);

    /** Guarda una foto de perfil y devuelve la ruta web (/uploads/fotos/fp-xxx.jpg). */
    String guardarFoto(MultipartFile archivo);
}

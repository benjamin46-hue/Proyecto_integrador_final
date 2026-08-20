package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final Set<String> EXTENSIONES_PERMITIDAS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final Path dirEvidencias;
    private final Path dirFotos;

    public FileStorageServiceImpl(@Value("${app.uploads.dir:uploads}") String uploadsDir) {
        this.dirEvidencias = Paths.get(uploadsDir, "evidencias").toAbsolutePath().normalize();
        this.dirFotos      = Paths.get(uploadsDir, "fotos").toAbsolutePath().normalize();
        try {
            Files.createDirectories(dirEvidencias);
            Files.createDirectories(dirFotos);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear los directorios de uploads: " + uploadsDir, e);
        }
    }

    @Override
    public String guardarEvidencia(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;

        String extension = extension(archivo.getOriginalFilename());
        if (!EXTENSIONES_PERMITIDAS.contains(extension))
            throw new IllegalArgumentException("Formato no permitido: solo imágenes (jpg, png, webp, gif)");

        String nombre = "ev-" + UUID.randomUUID() + "." + extension;
        try {
            Files.copy(archivo.getInputStream(), dirEvidencias.resolve(nombre),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la evidencia", e);
        }
        return "/uploads/evidencias/" + nombre;
    }

    @Override
    public String guardarFoto(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;

        String extension = extension(archivo.getOriginalFilename());
        if (!EXTENSIONES_PERMITIDAS.contains(extension))
            throw new IllegalArgumentException("Formato no permitido: solo imágenes (jpg, png, webp, gif)");

        String nombre = "fp-" + UUID.randomUUID() + "." + extension;
        try {
            Files.copy(archivo.getInputStream(), dirFotos.resolve(nombre),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la foto de perfil", e);
        }
        return "/uploads/fotos/" + nombre;
    }

    private String extension(String nombreOriginal) {
        if (nombreOriginal == null) return "";
        int punto = nombreOriginal.lastIndexOf('.');
        return punto < 0 ? "" : nombreOriginal.substring(punto + 1).toLowerCase();
    }
}

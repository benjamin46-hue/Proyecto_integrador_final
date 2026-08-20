package com.seguimientopromotor.util;

import java.util.List;

/**
 * Fuente única de verdad para los distritos de la provincia de Lima.
 *
 * Se usa en tres puntos del flujo de "zona" para que todos hablen el mismo idioma:
 *   1. El formulario de instituciones (distrito del colegio).
 *   2. El formulario de transporte (zona de cobertura, multi-distrito).
 *   3. La asignación automática de transporte ({@link #cubre}).
 *
 * La cobertura de un vehículo se guarda como varios distritos unidos por " - "
 * (p.ej. "Barranco - Miraflores"); {@link #cubre} comprueba pertenencia EXACTA
 * de un distrito, evitando los falsos positivos del antiguo match por substring.
 */
public final class DistritosLima {

    public static final String SEPARADOR = " - ";

    /** Los 43 distritos de la provincia de Lima, en orden alfabético. */
    public static final List<String> TODOS = List.of(
            "Ancón", "Ate", "Barranco", "Breña", "Carabayllo", "Cercado de Lima",
            "Chaclacayo", "Chorrillos", "Cieneguilla", "Comas", "El Agustino",
            "Independencia", "Jesús María", "La Molina", "La Victoria", "Lince",
            "Los Olivos", "Lurigancho", "Lurín", "Magdalena del Mar", "Miraflores",
            "Pachacámac", "Pucusana", "Pueblo Libre", "Puente Piedra", "Punta Hermosa",
            "Punta Negra", "Rímac", "San Bartolo", "San Borja", "San Isidro",
            "San Juan de Lurigancho", "San Juan de Miraflores", "San Luis",
            "San Martín de Porres", "San Miguel", "Santa Anita", "Santa María del Mar",
            "Santa Rosa", "Santiago de Surco", "Surquillo", "Villa El Salvador",
            "Villa María del Triunfo"
    );

    private DistritosLima() { }

    /**
     * ¿La zona de cobertura de un vehículo incluye el distrito indicado?
     * Compara por pertenencia exacta (sin distinguir mayúsculas/espacios),
     * separando la cobertura por " - ".
     */
    public static boolean cubre(String zonaCobertura, String distrito) {
        if (zonaCobertura == null || distrito == null) return false;
        String objetivo = distrito.trim();
        if (objetivo.isEmpty()) return false;
        for (String token : zonaCobertura.split(SEPARADOR)) {
            if (token.trim().equalsIgnoreCase(objetivo)) return true;
        }
        return false;
    }
}

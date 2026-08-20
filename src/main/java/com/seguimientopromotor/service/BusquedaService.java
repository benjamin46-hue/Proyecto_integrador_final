package com.seguimientopromotor.service;

import java.util.List;
import java.util.Map;

public interface BusquedaService {

    /**
     * Búsqueda global sobre alumnos, colegios, usuarios y visitas.
     * El resultado es un mapa con una lista por sección, listo para la vista.
     * Un promotor solo ve sus propios alumnos y visitas, y nunca la sección usuarios.
     */
    Map<String, List<Map<String, String>>> buscar(String q, boolean supervisor, String emailActual);
}

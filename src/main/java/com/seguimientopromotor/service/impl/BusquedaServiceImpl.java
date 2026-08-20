package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.model.Alumno;
import com.seguimientopromotor.model.Colegio;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.repository.AlumnoRepository;
import com.seguimientopromotor.repository.ColegioRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.BusquedaService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BusquedaServiceImpl implements BusquedaService {

    private final AlumnoRepository alumnoRepository;
    private final ColegioRepository colegioRepository;
    private final UsuarioRepository usuarioRepository;
    private final VisitaRepository visitaRepository;

    public BusquedaServiceImpl(AlumnoRepository alumnoRepository, ColegioRepository colegioRepository,
                               UsuarioRepository usuarioRepository, VisitaRepository visitaRepository) {
        this.alumnoRepository = alumnoRepository;
        this.colegioRepository = colegioRepository;
        this.usuarioRepository = usuarioRepository;
        this.visitaRepository = visitaRepository;
    }

    @Override
    public Map<String, List<Map<String, String>>> buscar(String q, boolean supervisor, String emailActual) {
        Map<String, List<Map<String, String>>> resultado = new LinkedHashMap<>();
        String termino = q == null ? "" : q.trim();
        if (termino.isBlank()) {
            resultado.put("alumnos", List.of());
            resultado.put("colegios", List.of());
            resultado.put("usuarios", List.of());
            resultado.put("visitas", List.of());
            return resultado;
        }

        List<Map<String, String>> alumnos = alumnoRepository
                .findTop20ByNombreContainingIgnoreCaseOrApellidoContainingIgnoreCaseOrDniContaining(
                        termino, termino, termino).stream()
                .filter(a -> supervisor || (a.getPromotor() != null && emailActual.equals(a.getPromotor().getEmail())))
                .map(this::alumnoFila)
                .toList();

        List<Map<String, String>> colegios = colegioRepository
                .findTop20ByNombreContainingIgnoreCaseOrDistritoContainingIgnoreCase(termino, termino).stream()
                .map(this::colegioFila)
                .toList();

        List<Map<String, String>> usuarios = supervisor
                ? usuarioRepository
                    .findTop20ByNombreContainingIgnoreCaseOrEmailContainingIgnoreCaseOrCodigoContainingIgnoreCase(
                            termino, termino, termino).stream()
                    .map(this::usuarioFila)
                    .toList()
                : List.of();

        List<Map<String, String>> visitas = visitaRepository
                .findTop20ByColegioDestinoContainingIgnoreCaseOrderByFechaProgramadaDesc(termino).stream()
                .filter(v -> supervisor || (v.getEmpleado() != null && emailActual.equals(v.getEmpleado().getEmail())))
                .map(this::visitaFila)
                .toList();

        resultado.put("alumnos", alumnos);
        resultado.put("colegios", colegios);
        resultado.put("usuarios", usuarios);
        resultado.put("visitas", visitas);
        return resultado;
    }

    private Map<String, String> alumnoFila(Alumno a) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("titulo",   a.getNombre() + " " + a.getApellido());
        m.put("subtitulo","DNI " + a.getDni() + " · " + valor(a.getColegioNombre()));
        m.put("extra",    a.getCarreraInteres() != null ? a.getCarreraInteres() : "");
        m.put("url",      "/alumnos");
        return m;
    }

    private Map<String, String> colegioFila(Colegio c) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("titulo",   c.getNombre());
        m.put("subtitulo", valor(c.getDireccion()) + " · " + valor(c.getDistrito()));
        m.put("extra",    c.getEstado() != null ? c.getEstado().name() : "");
        m.put("url",      "/instituciones");
        return m;
    }

    private Map<String, String> usuarioFila(Usuario u) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("titulo",   u.getNombre());
        m.put("subtitulo", u.getEmail() + " · " + valor(u.getCodigo()));
        m.put("extra",    u.getRol() != null ? u.getRol() : "");
        m.put("url",      "/usuarios");
        return m;
    }

    private Map<String, String> visitaFila(Visita v) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("titulo",   v.getColegioDestino());
        String quien = v.getEmpleado() != null ? v.getEmpleado().getNombre() : "Sin asignar";
        m.put("subtitulo", quien + " · " + (v.getFechaProgramada() != null ? v.getFechaProgramada().toString() : "—"));
        m.put("extra",    v.getEstado() != null ? v.getEstado().name() : "");
        m.put("url",      "/registro-visitas");
        return m;
    }

    private String valor(String s) {
        return s != null ? s : "—";
    }
}

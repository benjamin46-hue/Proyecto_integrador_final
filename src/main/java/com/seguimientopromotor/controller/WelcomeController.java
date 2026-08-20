package com.seguimientopromotor.controller;

import com.seguimientopromotor.dto.request.AlumnoRequest;
import com.seguimientopromotor.dto.request.ColegioRequest;
import com.seguimientopromotor.dto.request.TransporteRequest;
import com.seguimientopromotor.dto.request.UsuarioRequest;
import com.seguimientopromotor.dto.request.VisitaRequest;
import com.seguimientopromotor.exception.AutoEliminacionException;
import com.seguimientopromotor.exception.EmailDuplicadoException;
import com.seguimientopromotor.exception.FechaInvalidaException;
import com.seguimientopromotor.exception.PlacaDuplicadaException;
import com.seguimientopromotor.exception.UsuarioConHistorialException;
import com.seguimientopromotor.exception.VisitaConflictoException;
import com.seguimientopromotor.model.Alumno;
import com.seguimientopromotor.model.Colegio;
import com.seguimientopromotor.model.Transporte;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.service.AlertasService;
import com.seguimientopromotor.service.AlumnoService;
import com.seguimientopromotor.service.BusquedaService;
import com.seguimientopromotor.service.ColegioService;
import com.seguimientopromotor.service.FileStorageService;
import com.seguimientopromotor.service.NotificacionService;
import com.seguimientopromotor.service.ReportesService;
import com.seguimientopromotor.service.TransporteService;
import com.seguimientopromotor.service.UbicacionGpsService;
import com.seguimientopromotor.service.UsuarioService;
import com.seguimientopromotor.service.VisitaService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Controller
public class WelcomeController {

    private final UsuarioService usuarioService;
    private final VisitaService visitaService;
    private final ColegioService colegioService;
    private final UbicacionGpsService ubicacionService;
    private final TransporteService transporteService;
    private final AlumnoService alumnoService;
    private final ReportesService reportesService;
    private final AlertasService alertasService;
    private final FileStorageService fileStorageService;
    private final NotificacionService notificacionService;
    private final BusquedaService busquedaService;

    public WelcomeController(UsuarioService usuarioService, VisitaService visitaService,
                             ColegioService colegioService, UbicacionGpsService ubicacionService,
                             TransporteService transporteService, AlumnoService alumnoService,
                             ReportesService reportesService, AlertasService alertasService,
                             FileStorageService fileStorageService,
                             NotificacionService notificacionService,
                             BusquedaService busquedaService) {

        this.usuarioService = usuarioService;
        this.visitaService = visitaService;
        this.colegioService = colegioService;
        this.ubicacionService = ubicacionService;
        this.transporteService = transporteService;
        this.alumnoService = alumnoService;
        this.reportesService = reportesService;
        this.alertasService = alertasService;
        this.fileStorageService = fileStorageService;
        this.notificacionService = notificacionService;
        this.busquedaService = busquedaService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(Model model, Authentication auth) {
        boolean supervisor = isSupervisor(auth);
        java.time.LocalDate hoy = java.time.LocalDate.now();
        if (supervisor) {
            // Tarjeta "Visitas de hoy": conteos reales acotados a la fecha actual
            model.addAttribute("realizadas", visitaService.countByEstadoAndFecha(Visita.EstadoVisita.REALIZADA, hoy)
                                           + visitaService.countByEstadoAndFecha(Visita.EstadoVisita.VERIFICADA, hoy));
            model.addAttribute("pendientes", visitaService.countByEstadoAndFecha(Visita.EstadoVisita.PENDIENTE, hoy));
            model.addAttribute("canceladas", visitaService.countByEstadoAndFecha(Visita.EstadoVisita.CANCELADA, hoy));
            // Segunda tarjeta: equipo
            model.addAttribute("activos",    usuarioService.countByEstado(Usuario.EstadoUsuario.ACTIVO));
            model.addAttribute("inactivos",  usuarioService.countByEstado(Usuario.EstadoUsuario.INACTIVO));
            model.addAttribute("evidencias", visitaService.findTop3Recent());
        } else {
            String email = auth.getName();
            model.addAttribute("realizadas", visitaService.countByEstadoAndPromotorAndFecha(Visita.EstadoVisita.REALIZADA, email, hoy)
                                           + visitaService.countByEstadoAndPromotorAndFecha(Visita.EstadoVisita.VERIFICADA, email, hoy));
            model.addAttribute("pendientes", visitaService.countByEstadoAndPromotorAndFecha(Visita.EstadoVisita.PENDIENTE, email, hoy));
            model.addAttribute("canceladas", visitaService.countByEstadoAndPromotorAndFecha(Visita.EstadoVisita.CANCELADA, email, hoy));
            // Segunda tarjeta: captación de alumnos del promotor (relación Alumno.promotor)
            model.addAttribute("misAlumnos",      alumnoService.countByPromotor(email));
            model.addAttribute("misAlumnosAlto",  alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.ALTO, email));
            model.addAttribute("misAlumnosMedio", alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.MEDIO, email));
            model.addAttribute("evidencias",      visitaService.findTop3RecentByPromotor(email));
        }
        model.addAttribute("alertas", alertasService.getAlertas());
        model.addAttribute("enCampo", ubicacionService.countActivosEnCampo());

        // ===== Mapa Leaflet (serializa limpio como JSON inline) =====
        if (supervisor) {
            // El supervisor ve a todo el equipo, con la frescura de cada reporte
            var ubicaciones = ubicacionService.findAll();
            var marcadores = ubicaciones.stream()
                    .map(u -> Map.<String, Object>of(
                            "nombre",  u.getUsuarioNombre(),
                            "lat",     u.getLatitud(),
                            "lng",     u.getLongitud(),
                            "zona",    u.getZona() != null ? u.getZona() : "",
                            "estado",  u.getEstadoSenal() != null ? u.getEstadoSenal().name() : "INACTIVO",
                            "fresco",  u.getUltimaActualizacion() != null ? u.getUltimaActualizacion() : ""))
                    .toList();
            model.addAttribute("marcadores", marcadores);
            model.addAttribute("totalRastreados", ubicaciones.size());

            // Desglose de señal GPS, derivado de los MISMOS DTOs que pinta el mapa
            // (estado por frescura), para que la tarjeta y el mapa siempre coincidan.
            long gpsEnCampo = ubicaciones.stream()
                    .filter(u -> u.getEstadoSenal() == com.seguimientopromotor.model.UbicacionGps.EstadoSenal.EN_CAMPO).count();
            long gpsInactivos = ubicaciones.stream()
                    .filter(u -> u.getEstadoSenal() == com.seguimientopromotor.model.UbicacionGps.EstadoSenal.INACTIVO).count();
            long gpsSinSenal = ubicaciones.size() - gpsEnCampo - gpsInactivos; // RETRASO + SIN_GPS
            model.addAttribute("gpsEnCampo",   gpsEnCampo);
            model.addAttribute("gpsSinSenal",  gpsSinSenal);
            model.addAttribute("gpsInactivos", gpsInactivos);
        } else {
            // El promotor solo se ve A SÍ MISMO (privacidad): su pin y su estado
            var mi = ubicacionService.findDePromotor(auth.getName());
            model.addAttribute("miUbicacion", mi);
            java.util.List<Map<String, Object>> marcadores = new java.util.ArrayList<>();
            if (mi != null && mi.isUbicado()) {
                Map<String, Object> m = new java.util.HashMap<>();
                m.put("nombre", "Tú");
                m.put("lat",    mi.getLatitud());
                m.put("lng",    mi.getLongitud());
                m.put("zona",   mi.getZona() != null ? mi.getZona() : "");
                m.put("estado", mi.getEstado() != null ? mi.getEstado().name() : "INACTIVO");
                m.put("fresco", mi.getUltimaActualizacion() != null ? mi.getUltimaActualizacion() : "");
                marcadores.add(m);
            }
            model.addAttribute("marcadores", marcadores);
        }
        model.addAttribute("paginaActiva", "dashboard");
        return "dashboard";
    }

    @GetMapping("/usuarios")
    public String usuarios(Model model) {
        model.addAttribute("usuarios",      usuarioService.findAll());
        model.addAttribute("totalUsuarios", usuarioService.count());
        model.addAttribute("activos",       usuarioService.countByEstado(Usuario.EstadoUsuario.ACTIVO));
        model.addAttribute("inactivos",     usuarioService.countByEstado(Usuario.EstadoUsuario.INACTIVO));
        model.addAttribute("suspendidos",   usuarioService.countByEstado(Usuario.EstadoUsuario.SUSPENDIDO));
        model.addAttribute("paginaActiva",  "usuarios");
        return "usuarios";
    }

    @GetMapping("/registrar-visita")
    public String registrarVisita(@RequestParam(value = "colegio", required = false) String colegio,
                                  Model model, Authentication auth) {
        VisitaRequest visita = new VisitaRequest();
        // Preselección al venir desde el mapa de cobertura ("Programar visita" en el popup)
        if (colegio != null && !colegio.isBlank()) visita.setColegioDestino(colegio.trim());
        if (!isSupervisor(auth)) {
            // El promotor registra siempre en su propio nombre.
            // empleadoId lleva el id del usuario: el service lo resuelve a la entidad real.
            usuarioService.findByEmail(auth.getName()).ifPresent(u -> {
                visita.setEmpleadoNombre(u.getNombre());
                visita.setEmpleadoId(String.valueOf(u.getId()));
            });
        }
        model.addAttribute("visita",       visita);
        model.addAttribute("empleados",    usuarioService.findByEstado(Usuario.EstadoUsuario.ACTIVO));
        model.addAttribute("colegios",     colegioService.findByEstado(Colegio.EstadoColegio.ACTIVO));
        model.addAttribute("paginaActiva", "registrar-visita");
        return "registrar-visita";
    }

    @PostMapping("/registrar-visita")
    public String guardarVisita(@Valid @ModelAttribute VisitaRequest request, BindingResult binding,
                                Authentication auth) {
        if (binding.hasErrors())
            return "redirect:/registrar-visita?error=validacion";
        // Un promotor solo puede registrar visitas a SU propio nombre: el servidor
        // sobrescribe lo que venga del formulario (no se confía en los campos ocultos).
        if (!isSupervisor(auth)) {
            var yo = usuarioService.findByEmail(auth.getName()).orElse(null);
            if (yo == null) return "redirect:/registrar-visita?error=validacion";
            request.setEmpleadoId(String.valueOf(yo.getId()));
            request.setEmpleadoNombre(yo.getNombre());
        }
        try {
            visitaService.guardar(request);
        } catch (FechaInvalidaException e) {
            return "redirect:/registrar-visita?error=fechaPasada";
        } catch (VisitaConflictoException e) {
            return "redirect:/registrar-visita?error=conflicto";
        }
        return "redirect:/dashboard?visitaGuardada=true";
    }

    @GetMapping("/reportes")
    public String reportes(@RequestParam(required = false) String fechaDesde,
                           @RequestParam(required = false) String fechaHasta,
                           @RequestParam(required = false) String promotor,
                           Model model) {
        java.time.LocalDate desde = (fechaDesde != null && !fechaDesde.isBlank())
                ? java.time.LocalDate.parse(fechaDesde) : null;
        java.time.LocalDate hasta = (fechaHasta != null && !fechaHasta.isBlank())
                ? java.time.LocalDate.parse(fechaHasta) : null;
        var data = reportesService.generarReporte(desde, hasta, promotor);
        model.addAttribute("visitas",             data.getVisitas());
        model.addAttribute("totalVisitas",        data.getTotalVisitas());
        model.addAttribute("realizadas",          data.getRealizadas());
        model.addAttribute("verificadas",         data.getVerificadas());
        model.addAttribute("pendientes",          data.getPendientes());
        model.addAttribute("canceladas",          data.getCanceladas());
        model.addAttribute("instituciones",       data.getInstituciones());
        model.addAttribute("evidencias",          data.getEvidencias());
        model.addAttribute("totalAlumnos",        data.getTotalAlumnos());
        model.addAttribute("tasaCumplimiento",    data.getTasaCumplimiento());
        model.addAttribute("resumenPromotores",   data.getResumenPromotores());
        model.addAttribute("visitasPorDistrito",  data.getVisitasPorDistrito());
        model.addAttribute("alumnosPorInteres",   data.getAlumnosPorInteres());
        model.addAttribute("filtroFechaDesde",    fechaDesde);
        model.addAttribute("filtroFechaHasta",    fechaHasta);
        model.addAttribute("filtroPromotor",      promotor);
        model.addAttribute("paginaActiva",        "reportes");
        return "reportes";
    }

    @GetMapping("/historial")
    public String historial() {
        return "redirect:/registro-visitas";
    }

    // ===== REGISTRO VISITAS + TRANSPORTE (COMPLETAR) =====

    @GetMapping("/registro-visitas")
    public String registroVisitas(Model model, Authentication auth) {
        Sort sort = Sort.by(Sort.Direction.DESC, "fechaProgramada", "horaEstimada");
        if (isSupervisor(auth)) {
            model.addAttribute("visitas",    visitaService.findAll(sort));
            model.addAttribute("pendientes", visitaService.countByEstado(Visita.EstadoVisita.PENDIENTE));
            model.addAttribute("realizadas", visitaService.countByEstado(Visita.EstadoVisita.REALIZADA));
            model.addAttribute("canceladas", visitaService.countByEstado(Visita.EstadoVisita.CANCELADA));
        } else {
            String email = auth.getName();
            model.addAttribute("visitas",    visitaService.findByPromotor(email, sort));
            model.addAttribute("pendientes", visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.PENDIENTE, email));
            model.addAttribute("realizadas", visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.REALIZADA, email));
            model.addAttribute("canceladas", visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.CANCELADA, email));
        }
        model.addAttribute("colegios",    colegioService.findAll());
        model.addAttribute("paginaActiva", "registro-visitas");
        return "registro-visitas";
    }

    @PostMapping("/registro-visitas/{id}/editar")
    public String editarVisita(@PathVariable Long id,
                                 @Valid @ModelAttribute VisitaRequest request,
                                 BindingResult binding, Authentication auth) {
        if (!puedeGestionarVisita(id, auth))
            return "redirect:/registro-visitas?error=permiso";
        if (binding.hasErrors()) {
            return "redirect:/registro-visitas?error=validacion";
        }
        visitaService.actualizar(id, request);
        return "redirect:/registro-visitas?actualizado=true";
    }


    @PostMapping("/registro-visitas/{id}/completar")
    public String completarVisita(@PathVariable("id") Long id,
                                  @RequestParam(value = "evidencia", required = false) MultipartFile evidencia,
                                  Authentication auth) {
        if (!puedeGestionarVisita(id, auth))
            return "redirect:/registro-visitas?error=permiso";
        try {
            visitaService.completarVisita(id, evidencia);
        } catch (IllegalArgumentException e) {
            return "redirect:/registro-visitas?error=formato";
        }
        return "redirect:/registro-visitas?completado=true";
    }

    /** El promotor adjunta la foto de evidencia a una visita ya realizada. */
    @PostMapping("/registro-visitas/{id}/evidencia")
    public String subirEvidencia(@PathVariable("id") Long id,
                                 @RequestParam("evidencia") MultipartFile evidencia,
                                 Authentication auth) {
        if (!puedeGestionarVisita(id, auth))
            return "redirect:/registro-visitas?error=permiso";
        try {
            visitaService.subirEvidencia(id, evidencia);
        } catch (IllegalArgumentException e) {
            return "redirect:/registro-visitas?error=formato";
        }
        return "redirect:/registro-visitas?evidenciaSubida=true";
    }

    @PostMapping("/registro-visitas/{id}/cancelar")
    public String cancelarVisita(@PathVariable("id") Long id, Authentication auth) {
        if (!puedeGestionarVisita(id, auth))
            return "redirect:/registro-visitas?error=permiso";
        visitaService.cancelarVisita(id);
        return "redirect:/registro-visitas?cancelado=true";
    }

    /** Un promotor solo puede operar sus propias visitas; el supervisor, todas. */
    private boolean puedeGestionarVisita(Long visitaId, Authentication auth) {
        return isSupervisor(auth) || visitaService.perteneceA(visitaId, auth.getName());
    }

    /** Solo el supervisor valida la evidencia de una visita realizada. */
    @PostMapping("/registro-visitas/{id}/verificar")
    public String verificarVisita(@PathVariable("id") Long id, Authentication auth) {
        if (!isSupervisor(auth)) return "redirect:/registro-visitas";
        boolean verificada = visitaService.verificarVisita(id);
        return verificada
                ? "redirect:/registro-visitas?verificado=true"
                : "redirect:/registro-visitas?error=evidencia";
    }


    @GetMapping("/perfil")
    public String perfil(Model model, Authentication auth) {
        String email = auth.getName();
        usuarioService.findByEmail(email).ifPresent(u -> model.addAttribute("usuario", u));

        boolean supervisor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPERVISOR"));

        // Actividad derivada de relaciones reales (Visita.empleado, Alumno.promotor).
        // El supervisor ve el agregado del equipo; el promotor, lo suyo.
        long realizadas, pendientes, canceladas, alumnos, alumnosAlto, alumnosMedio, alumnosBajo;
        if (supervisor) {
            realizadas  = visitaService.countByEstado(Visita.EstadoVisita.REALIZADA)
                        + visitaService.countByEstado(Visita.EstadoVisita.VERIFICADA);
            pendientes  = visitaService.countByEstado(Visita.EstadoVisita.PENDIENTE);
            canceladas  = visitaService.countByEstado(Visita.EstadoVisita.CANCELADA);
            alumnos     = alumnoService.count();
            alumnosAlto  = alumnoService.countByNivelInteres(Alumno.NivelInteres.ALTO);
            alumnosMedio = alumnoService.countByNivelInteres(Alumno.NivelInteres.MEDIO);
            alumnosBajo  = alumnoService.countByNivelInteres(Alumno.NivelInteres.BAJO);
            model.addAttribute("ambito", "Actividad del equipo");
            model.addAttribute("ultimasVisitas", visitaService.findTop3Recent());
        } else {
            realizadas  = visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.REALIZADA, email)
                        + visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.VERIFICADA, email);
            pendientes  = visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.PENDIENTE, email);
            canceladas  = visitaService.countByEstadoAndPromotor(Visita.EstadoVisita.CANCELADA, email);
            alumnos     = alumnoService.countByPromotor(email);
            alumnosAlto  = alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.ALTO, email);
            alumnosMedio = alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.MEDIO, email);
            alumnosBajo  = alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.BAJO, email);
            model.addAttribute("ambito", "Mi actividad");
            model.addAttribute("ultimasVisitas", visitaService.findTop3RecentByPromotor(email));
        }
        long activas = realizadas + pendientes;
        int tasa = activas == 0 ? 0 : (int) Math.round(realizadas * 100.0 / activas);

        model.addAttribute("miVisitas",    realizadas + pendientes + canceladas);
        model.addAttribute("miRealizadas", realizadas);
        model.addAttribute("miPendientes", pendientes);
        model.addAttribute("miAlumnos",    alumnos);
        model.addAttribute("miTasa",       tasa);
        model.addAttribute("alumnosAlto",  alumnosAlto);
        model.addAttribute("alumnosMedio", alumnosMedio);
        model.addAttribute("alumnosBajo",  alumnosBajo);
        model.addAttribute("paginaActiva", "perfil");
        return "perfil";
    }

    @PostMapping("/perfil/foto")
    public String subirFotoPerfil(@RequestParam("foto") MultipartFile foto, Authentication auth) {
        try {
            String ruta = fileStorageService.guardarFoto(foto);
            if (ruta != null) usuarioService.guardarFotoPerfil(auth.getName(), ruta);
        } catch (IllegalArgumentException e) {
            return "redirect:/perfil?error=formato";
        }
        return "redirect:/perfil?fotoActualizada=true";
    }

    @GetMapping("/seguimiento-gps")
    public String seguimientoGps(Model model) {
        var colegiosMapa = colegioService.findAllParaMapa();
        var distritos = colegiosMapa.stream()
                .map(c -> c.getDistrito())
                .filter(d -> d != null && !d.isBlank())
                .distinct().sorted().toList();
        // Roster completo de promotores activos (incluye los que aún no reportan GPS)
        var promotores = ubicacionService.findSeguimientoPromotores();
        model.addAttribute("colegiosMapa", colegiosMapa);
        model.addAttribute("distritos",    distritos);
        model.addAttribute("sinUbicar",    colegiosMapa.stream().filter(c -> c.getLatitud() == null).count());
        model.addAttribute("ubicaciones",  promotores);
        model.addAttribute("promSinUbicacion",
                promotores.stream().filter(p -> !p.isUbicado()).count());
        model.addAttribute("paginaActiva", "seguimiento-gps");
        return "seguimiento-gps";
    }

    // ===== UBICACIÓN EN TIEMPO REAL =====

    /** El navegador del promotor reporta sus coordenadas (Geolocation API + fetch). */
    @PostMapping("/ubicacion/reportar")
    @ResponseBody
    public Map<String, Object> reportarUbicacion(@RequestParam("lat") double lat,
                                                 @RequestParam("lng") double lng,
                                                 Authentication auth) {
        // Rechaza coordenadas fuera de rango (reporte corrupto) antes de persistir
        if (lat < -90 || lat > 90 || lng < -180 || lng > 180)
            return Map.of("ok", false, "error", "coordenadas fuera de rango");
        boolean registrado = ubicacionService.registrarUbicacion(auth.getName(), lat, lng);
        return Map.of("ok", registrado);
    }

    /** Ubicación propia del promotor autenticado: su dashboard la sondea cada 30 s. */
    @GetMapping("/ubicacion/mia")
    @ResponseBody
    public Map<String, Object> miUbicacion(Authentication auth) {
        var mi = ubicacionService.findDePromotor(auth.getName());
        Map<String, Object> m = new java.util.HashMap<>();
        boolean ubicado = mi != null && mi.isUbicado();
        m.put("ubicado", ubicado);
        if (ubicado) {
            m.put("lat",    mi.getLatitud());
            m.put("lng",    mi.getLongitud());
            m.put("estado", mi.getEstado() != null ? mi.getEstado().name() : "INACTIVO");
            m.put("fresco", mi.getUltimaActualizacion());
            m.put("zona",   mi.getZona() != null ? mi.getZona() : "");
        }
        return m;
    }

    /** Posiciones frescas de los promotores: el mapa del supervisor las sondea cada 30 s. */
    @GetMapping("/ubicacion/promotores")
    @ResponseBody
    public Object ubicacionesPromotores() {
        // Roster completo: incluye promotores sin GPS (lat/lng null → no van al mapa,
        // pero sí a la lista). Por los null se usa HashMap en vez de Map.of.
        return ubicacionService.findSeguimientoPromotores().stream()
                .map(p -> {
                    java.util.Map<String, Object> m = new java.util.HashMap<>();
                    m.put("nombre",  p.getNombre());
                    m.put("lat",     p.getLatitud());
                    m.put("lng",     p.getLongitud());
                    m.put("zona",    p.getZona() != null ? p.getZona() : "");
                    m.put("estado",  p.getEstado() != null ? p.getEstado().name() : "INACTIVO");
                    m.put("hace",    p.getUltimaActualizacion());
                    m.put("ubicado", p.isUbicado());
                    return m;
                })
                .toList();
    }

    // ===== TRANSPORTE =====

    @GetMapping("/transporte")
    public String transporte(Model model) {
        var stats = transporteService.getStats();
        model.addAttribute("transportes",     stats.getTransportes());
        model.addAttribute("disponibles",     stats.getDisponibles());
        model.addAttribute("enRuta",          stats.getEnRuta());
        model.addAttribute("mantenimiento",   stats.getMantenimiento());
        model.addAttribute("nuevoTransporte", new TransporteRequest());
        model.addAttribute("paginaActiva",    "transporte");
        return "transporte";
    }

    @PostMapping("/transporte")
    public String guardarTransporte(@Valid @ModelAttribute("nuevoTransporte") TransporteRequest request,
                                    BindingResult binding) {
        if (binding.hasErrors())
            return "redirect:/transporte?error=validacion";
        try {
            transporteService.guardar(request);
            return "redirect:/transporte?guardado=true";
        } catch (PlacaDuplicadaException e) {
            return "redirect:/transporte?error=placa";
        }
    }

    @PostMapping("/transporte/{id}/editar")
    public String editarTransporte(@PathVariable Long id,
                                   @Valid @ModelAttribute("nuevoTransporte") TransporteRequest request,
                                   BindingResult binding) {
        if (binding.hasErrors())
            return "redirect:/transporte?error=validacion";
        try {
            transporteService.actualizar(id, request);
            return "redirect:/transporte?editado=true";
        } catch (PlacaDuplicadaException e) {
            return "redirect:/transporte?error=placa";
        }
    }

    @PostMapping("/transporte/{id}/eliminar")
    public String eliminarTransporte(@PathVariable Long id) {
        // Si tenía una visita pendiente reservada, esa visita queda sin vehículo:
        // se informa para que el supervisor reasigne.
        boolean teniaReserva = transporteService.tieneReservaActiva(id);
        transporteService.deleteById(id);
        return teniaReserva
                ? "redirect:/transporte?eliminado=true&liberado=true"
                : "redirect:/transporte?eliminado=true";
    }

    @PostMapping("/transporte/{id}/estado")
    public String cambiarEstadoTransporte(@PathVariable Long id, @RequestParam String estado) {
        try {
            transporteService.cambiarEstado(id, Transporte.EstadoTransporte.valueOf(estado));
        } catch (IllegalArgumentException e) {
            return "redirect:/transporte?error=estado";
        }
        return "redirect:/transporte?actualizado=true";
    }

    // ===== INSTITUCIONES =====

    @GetMapping("/instituciones")
    public String instituciones(Model model) {
        model.addAttribute("colegios",     colegioService.findAll());
        model.addAttribute("nuevoColegio", new ColegioRequest());
        model.addAttribute("paginaActiva", "instituciones");
        return "instituciones";
    }

    @PostMapping("/instituciones")
    public String guardarInstitucion(@Valid @ModelAttribute("nuevoColegio") ColegioRequest request,
                                     BindingResult binding) {
        if (binding.hasErrors())
            return "redirect:/instituciones?error=validacion";
        colegioService.guardar(request);
        return "redirect:/instituciones?guardado=true";
    }

    @PostMapping("/instituciones/{id}/editar")
    public String editarInstitucion(@PathVariable Long id, @ModelAttribute ColegioRequest request) {
        colegioService.actualizar(id, request);
        return "redirect:/instituciones?actualizado=true";
    }

    @PostMapping("/instituciones/{id}/estado")
    public String cambiarEstadoInstitucion(@PathVariable Long id, @RequestParam String estado) {
        colegioService.cambiarEstado(id, Colegio.EstadoColegio.valueOf(estado));
        return "redirect:/instituciones?actualizado=true";
    }

    @PostMapping("/instituciones/{id}/eliminar")
    public String eliminarInstitucion(@PathVariable Long id) {
        colegioService.deleteById(id);
        return "redirect:/instituciones?eliminado=true";
    }

    // ===== ALUMNOS =====

    @GetMapping("/alumnos")
    public String alumnos(Model model, Authentication auth) {
        Sort sort = Sort.by(Sort.Direction.DESC, "fechaRegistro");
        if (isSupervisor(auth)) {
            model.addAttribute("alumnos",      alumnoService.findAll(sort));
            model.addAttribute("totalAlumnos", alumnoService.count());
            model.addAttribute("interesAlto",  alumnoService.countByNivelInteres(Alumno.NivelInteres.ALTO));
            model.addAttribute("interesMedio", alumnoService.countByNivelInteres(Alumno.NivelInteres.MEDIO));
            model.addAttribute("interesBajo",  alumnoService.countByNivelInteres(Alumno.NivelInteres.BAJO));
        } else {
            String email = auth.getName();
            model.addAttribute("alumnos",      alumnoService.findByPromotor(email, sort));
            model.addAttribute("totalAlumnos", alumnoService.countByPromotor(email));
            model.addAttribute("interesAlto",  alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.ALTO, email));
            model.addAttribute("interesMedio", alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.MEDIO, email));
            model.addAttribute("interesBajo",  alumnoService.countByNivelInteresAndPromotor(Alumno.NivelInteres.BAJO, email));
        }
        model.addAttribute("nuevoAlumno",  new AlumnoRequest());
        model.addAttribute("colegios",     colegioService.findByEstado(Colegio.EstadoColegio.ACTIVO));
        model.addAttribute("paginaActiva", "alumnos");
        return "alumnos";
    }

    @PostMapping("/alumnos")
    public String guardarAlumno(@Valid @ModelAttribute AlumnoRequest request, BindingResult binding,
                                Authentication auth) {
        if (binding.hasErrors())
            return "redirect:/alumnos?error=validacion";
        alumnoService.guardar(request, auth.getName());
        return "redirect:/alumnos?guardado=true";
    }

    @PostMapping("/alumnos/{id}/editar")
    public String editarAlumno(@PathVariable Long id, @ModelAttribute AlumnoRequest request,
                               Authentication auth) {
        if (!isSupervisor(auth) && !alumnoService.perteneceA(id, auth.getName()))
            return "redirect:/alumnos?error=permiso";
        alumnoService.actualizar(id, request);
        return "redirect:/alumnos?actualizado=true";
    }

    @PostMapping("/alumnos/{id}/eliminar")
    public String eliminarAlumno(@PathVariable Long id, Authentication auth) {
        if (!isSupervisor(auth) && !alumnoService.perteneceA(id, auth.getName()))
            return "redirect:/alumnos?error=permiso";
        alumnoService.deleteById(id);
        return "redirect:/alumnos?eliminado=true";
    }

    // ===== CRUD USUARIOS =====

    @PostMapping("/usuarios")
    public String crearUsuario(@Valid @ModelAttribute UsuarioRequest request, BindingResult binding) {
        if (binding.hasErrors())
            return "redirect:/usuarios?error=validacion";
        try {
            usuarioService.crear(request);
            return "redirect:/usuarios?guardado=true";
        } catch (EmailDuplicadoException e) {
            return "redirect:/usuarios?error=email";
        }
    }

    @PostMapping("/usuarios/{id}/editar")
    public String editarUsuario(@PathVariable Long id,
                                @Valid @ModelAttribute UsuarioRequest request, BindingResult binding) {
        if (binding.hasErrors())
            return "redirect:/usuarios?error=validacion";
        try {
            usuarioService.actualizar(id, request);
            return "redirect:/usuarios?actualizado=true";
        } catch (EmailDuplicadoException e) {
            return "redirect:/usuarios?error=email";
        }
    }

    @PostMapping("/usuarios/{id}/eliminar")
    public String eliminarUsuario(@PathVariable Long id, Authentication auth) {
        try {
            usuarioService.deleteById(id, auth.getName());
            return "redirect:/usuarios?eliminado=true";
        } catch (AutoEliminacionException e) {
            return "redirect:/usuarios?error=propio";
        } catch (UsuarioConHistorialException e) {
            return "redirect:/usuarios?error=historial";
        }
    }

    @PostMapping("/usuarios/{id}/estado")
    public String cambiarEstadoUsuario(@PathVariable Long id, @RequestParam String estado) {
        try {
            usuarioService.cambiarEstado(id, Usuario.EstadoUsuario.valueOf(estado));
        } catch (IllegalArgumentException e) {
            return "redirect:/usuarios?error=estado";
        }
        return "redirect:/usuarios?actualizado=true";
    }

    // ===== CAMBIO DE CONTRASEÑA =====

    @PostMapping("/perfil/password")
    public String cambiarPassword(@RequestParam String passwordActual,
                                  @RequestParam String passwordNueva,
                                  @RequestParam String passwordConfirma,
                                  Authentication auth) {
        if (!usuarioService.verificarPassword(auth.getName(), passwordActual))
            return "redirect:/perfil?error=actual";
        if (!passwordNueva.equals(passwordConfirma))
            return "redirect:/perfil?error=confirmacion";
        if (passwordNueva.length() < 3)
            return "redirect:/perfil?error=corta";
        usuarioService.cambiarPassword(auth.getName(), passwordNueva);
        return "redirect:/perfil?passwordCambiada=true";
    }

    // ===== BÚSQUEDA GLOBAL =====

    @GetMapping("/buscar")
    public String buscar(@RequestParam(value = "q", required = false) String q,
                         Model model, Authentication auth) {
        boolean supervisor = isSupervisor(auth);
        var resultados = busquedaService.buscar(q, supervisor, auth.getName());
        long total = resultados.values().stream().mapToLong(java.util.List::size).sum();
        model.addAttribute("q",            q != null ? q : "");
        model.addAttribute("resAlumnos",   resultados.get("alumnos"));
        model.addAttribute("resColegios",  resultados.get("colegios"));
        model.addAttribute("resUsuarios",  resultados.get("usuarios"));
        model.addAttribute("resVisitas",   resultados.get("visitas"));
        model.addAttribute("totalResultados", total);
        model.addAttribute("paginaActiva", "buscar");
        return "buscar";
    }

    // ===== NOTIFICACIONES =====

    /** Últimas notificaciones del usuario; la campana del topbar las pide al abrirse. */
    @GetMapping("/notificaciones")
    @ResponseBody
    public Object notificaciones(Authentication auth) {
        return notificacionService.ultimas(auth.getName());
    }

    @PostMapping("/notificaciones/leidas")
    @ResponseBody
    public Map<String, Object> marcarNotificacionesLeidas(Authentication auth) {
        notificacionService.marcarLeidas(auth.getName());
        return Map.of("ok", true);
    }

    @GetMapping("/test")
    @ResponseBody
    public String test() {
        return "FUNCIONA";
    }

    // ──────────────────────────────────
    //  Helpers de rol
    // ──────────────────────────────────

    private boolean isSupervisor(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_SUPERVISOR"));
    }
}

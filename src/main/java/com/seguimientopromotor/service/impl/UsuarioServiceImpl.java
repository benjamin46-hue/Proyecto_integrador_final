package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.dto.request.UsuarioRequest;
import com.seguimientopromotor.dto.response.UsuarioDto;
import com.seguimientopromotor.exception.AutoEliminacionException;
import com.seguimientopromotor.exception.EmailDuplicadoException;
import com.seguimientopromotor.exception.UsuarioConHistorialException;
import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.model.Visita;
import com.seguimientopromotor.repository.AlumnoRepository;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.repository.VisitaRepository;
import com.seguimientopromotor.service.UsuarioService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.Optional;

@Service
public class UsuarioServiceImpl implements UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final VisitaRepository visitaRepository;
    private final AlumnoRepository alumnoRepository;
    private final PasswordEncoder passwordEncoder;
    private static final Logger logger = LoggerFactory.getLogger(UsuarioServiceImpl.class); // ← agrega aquí

    public UsuarioServiceImpl(UsuarioRepository usuarioRepository,
                              VisitaRepository visitaRepository,
                              AlumnoRepository alumnoRepository,
                              PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.visitaRepository = visitaRepository;
        this.alumnoRepository = alumnoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<UsuarioDto> findAll() {
        return usuarioRepository.findAll().stream().map(this::toDto).toList();
    }

    @Override
    public long count() {
        return usuarioRepository.count();
    }

    @Override
    public long countByEstado(Usuario.EstadoUsuario estado) {
        return usuarioRepository.countByEstado(estado);
    }

    @Override
    public List<UsuarioDto> findByEstado(Usuario.EstadoUsuario estado) {
        return usuarioRepository.findByEstado(estado).stream().map(this::toDto).toList();
    }

    @Override
    public Optional<UsuarioDto> findByEmail(String email) {
        return usuarioRepository.findByEmail(email).map(this::toDto);
    }

    @Override
    public Optional<UsuarioDto> findById(Long id) {
        return usuarioRepository.findById(id).map(this::toDto);
    }

    @Override
public UsuarioDto crear(UsuarioRequest request) {
    logger.debug("Intentando crear usuario con email: {}", request.getEmail());
    if (usuarioRepository.findByEmail(request.getEmail()).isPresent()) {
        logger.error("Email duplicado detectado: {}", request.getEmail());
        throw new EmailDuplicadoException(request.getEmail());
    }
    Usuario u = new Usuario();
    u.setNombre(request.getNombre());
    u.setEmail(request.getEmail());
    String raw = request.getPassword();
    u.setPassword(passwordEncoder.encode(raw));
    u.setZona(request.getZona());
    u.setRol(request.getRol());
    u.setEstado(Usuario.EstadoUsuario.ACTIVO);
    Usuario guardado = usuarioRepository.save(u);
    guardado.setCodigo("E3" + String.format("%04d", guardado.getId()));
    logger.info("Usuario creado exitosamente: {}", request.getNombre());
    return toDto(usuarioRepository.save(guardado));
}

    @Override
    public UsuarioDto actualizar(Long id, UsuarioRequest request) {
        Usuario u = usuarioRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado: " + id));
        // El email debe seguir siendo único entre los demás usuarios
        usuarioRepository.findByEmail(request.getEmail()).ifPresent(otro -> {
            if (!otro.getId().equals(id)) throw new EmailDuplicadoException(request.getEmail());
        });
        u.setNombre(request.getNombre());
        u.setEmail(request.getEmail());
        u.setZona(request.getZona());
        u.setRol(request.getRol());
        // La contraseña solo cambia si se escribió una nueva
        if (request.getPassword() != null && !request.getPassword().isBlank())
            u.setPassword(passwordEncoder.encode(request.getPassword()));
        return toDto(usuarioRepository.save(u));
    }

    @Override
    public void deleteById(Long id, String currentUserEmail) {
        usuarioRepository.findByEmail(currentUserEmail).ifPresent(current -> {
            if (current.getId().equals(id)) throw new AutoEliminacionException();
        });
        // Borrar un promotor con visitas o alumnos rompería las FK (empleado_id / promotor_id):
        // se bloquea y se sugiere suspender la cuenta.
        long visitas = visitaRepository.countByEmpleado_Id(id);
        long alumnos = alumnoRepository.countByPromotor_Id(id);
        if (visitas > 0 || alumnos > 0)
            throw new UsuarioConHistorialException(visitas, alumnos);
        usuarioRepository.deleteById(id);
    }

    @Override
    public void cambiarEstado(Long id, Usuario.EstadoUsuario nuevoEstado) {
        usuarioRepository.findById(id).ifPresent(u -> {
            u.setEstado(nuevoEstado);
            usuarioRepository.save(u);
        });
    }

    @Override
    public boolean verificarPassword(String email, String passwordActual) {
        return usuarioRepository.findByEmail(email)
                .map(u -> passwordEncoder.matches(passwordActual, u.getPassword()))
                .orElse(false);
    }

    @Override
    public void cambiarPassword(String email, String passwordNueva) {
        usuarioRepository.findByEmail(email).ifPresent(u -> {
            u.setPassword(passwordEncoder.encode(passwordNueva));
            usuarioRepository.save(u);
        });
    }

    @Override
    public void guardarFotoPerfil(String email, String ruta) {
        usuarioRepository.findByEmail(email).ifPresent(u -> {
            u.setFotoPerfil(ruta);
            usuarioRepository.save(u);
        });
    }

    // Los conteos de visitas y alumnos se DERIVAN de las relaciones reales
    // (Visita.empleado, Alumno.promotor), no del contador denormalizado del entity.
    private UsuarioDto toDto(Usuario u) {
        long total = visitaRepository.countByEmpleado_Id(u.getId());
        long realizadas = visitaRepository.countByEmpleado_IdAndEstadoIn(u.getId(),
                List.of(Visita.EstadoVisita.REALIZADA, Visita.EstadoVisita.VERIFICADA));
        long alumnos = alumnoRepository.countByPromotor_Id(u.getId());
        return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(),
                u.getZona(), u.getRol(), u.getEstado(),
                (int) total, u.getCodigo(), u.getFotoPerfil(),
                (int) realizadas, (int) alumnos);
    }
}

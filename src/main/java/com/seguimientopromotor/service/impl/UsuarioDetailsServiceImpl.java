package com.seguimientopromotor.service.impl;

import com.seguimientopromotor.model.Usuario;
import com.seguimientopromotor.repository.UsuarioRepository;
import com.seguimientopromotor.service.LoginAttemptService;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsuarioDetailsServiceImpl implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final LoginAttemptService loginAttemptService;

    public UsuarioDetailsServiceImpl(UsuarioRepository usuarioRepository,
                                     LoginAttemptService loginAttemptService) {
        this.usuarioRepository = usuarioRepository;
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        
        // Anti fuerza bruta: la cuenta queda bloqueada 30 s tras 5 intentos fallidos
        if (loginAttemptService.estaBloqueado(email)) {
            throw new LockedException("Cuenta bloqueada temporalmente: " + email);
        }

        Usuario usuario = usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        if (usuario.getEstado() == Usuario.EstadoUsuario.SUSPENDIDO) {
            throw new UsernameNotFoundException("Usuario suspendido: " + email);
        }

        return User.builder()
                .username(usuario.getEmail())
                .password(usuario.getPassword())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol())))
                .build();
    }
}

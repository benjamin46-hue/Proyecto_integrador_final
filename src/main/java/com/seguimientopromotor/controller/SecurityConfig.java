package com.seguimientopromotor.controller;

import com.seguimientopromotor.service.LoginAttemptService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final LoginAttemptService loginAttemptService;

    public SecurityConfig(UserDetailsService userDetailsService,
                          LoginAttemptService loginAttemptService) {
        this.userDetailsService = userDetailsService;
        this.loginAttemptService = loginAttemptService;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // Sin esto, el token CSRF se genera de forma diferida (al renderizar el form).
        // En /login tras un logout no hay sesión y la respuesta ya está parcialmente
        // enviada cuando el form pide el token → no se puede crear la sesión y el
        // render explota a la mitad. Con carga inmediata, el token (y la sesión)
        // se crean al inicio del request.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf.csrfTokenRequestHandler(csrfHandler))
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/actuator/**").permitAll()
                // Solo supervisores (incluye el JSON de posiciones que sondea el mapa)
                .requestMatchers("/usuarios/**", "/reportes", "/seguimiento-gps",
                                 "/ubicacion/promotores",
                                 "/transporte/**", "/instituciones/**").hasRole("SUPERVISOR")
                // Promotores y supervisores
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(successHandler())
                .failureHandler(failureHandler())
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .permitAll()
            );

        return http.build();
    }

    /** Login correcto: limpia el contador de intentos fallidos y entra al dashboard. */
    @Bean
    public AuthenticationSuccessHandler successHandler() {
        return (request, response, authentication) -> {
            loginAttemptService.registrarExito(authentication.getName());
            response.sendRedirect("/dashboard");
        };
    }

    /** Login fallido: cuenta el intento y distingue el bloqueo temporal del error normal. */
    @Bean
    public AuthenticationFailureHandler failureHandler() {
        return (request, response, exception) -> {
            String username = request.getParameter("username");
            if (!(exception instanceof LockedException)) {
                loginAttemptService.registrarFallo(username);
            }
            boolean bloqueado = exception instanceof LockedException
                    || loginAttemptService.estaBloqueado(username);
            response.sendRedirect(bloqueado ? "/login?error=bloqueado" : "/login?error");
        };
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

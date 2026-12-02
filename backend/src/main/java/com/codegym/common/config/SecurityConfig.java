package com.codegym.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/**
 * Login minimo a utente singolo, basato su sessione.
 *
 * - Credenziali lette da configurazione (.env), password conservata solo come hash in memoria.
 * - Protezione CSRF per SPA: il token viaggia nel cookie XSRF-TOKEN e torna nell'header X-XSRF-TOKEN.
 * - Le API rispondono 401 invece di redirigere a una pagina di login.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/health", "/api/auth/csrf").permitAll()
                        .anyRequest().authenticated())
                .csrf(csrf -> csrf.spa())
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        .successHandler((req, res, auth) -> res.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler((req, res, ex) -> res.setStatus(HttpStatus.UNAUTHORIZED.value()))
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
        return http.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(CodeGymProperties properties, PasswordEncoder encoder) {
        CodeGymProperties.Auth auth = properties.auth();
        if (isBlank(auth.username()) || isBlank(auth.password())) {
            throw new IllegalStateException("CODEGYM_USERNAME e CODEGYM_PASSWORD devono essere configurati nel file .env");
        }
        return new InMemoryUserDetailsManager(User.withUsername(auth.username())
                .password(encoder.encode(auth.password()))
                .roles("USER")
                .build());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

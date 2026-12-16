package com.codegym.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/**
 * Login con due account (admin e studente), basato su sessione.
 *
 * - Admin: unico ruolo che può creare, modificare o eliminare materie, moduli, argomenti, lezioni ed esercizi.
 * - Studente: legge tutto, esegue gli esercizi, usa Feynman e il coach. Le restrizioni sono qui sul backend,
 *   il frontend nasconde solo i pulsanti.
 *
 * - Credenziali lette da configurazione (.env), password conservata solo come hash in memoria.
 * - Protezione CSRF per SPA: il token viaggia nel cookie XSRF-TOKEN e torna nell'header X-XSRF-TOKEN.
 * - Le API rispondono 401 invece di redirigere a una pagina di login.
 */
@Configuration
public class SecurityConfig {

    /** Percorsi di definizione dei contenuti. I sotto-percorsi di azione (bozza, esecuzioni, Feynman, coach) non sono qui. */
    static final String[] CONTENT_DEFINITIONS = {
            "/api/subjects/**",
            "/api/modules/**",
            "/api/topics/*",
            "/api/topics/*/lessons",
            "/api/topics/*/exercises",
            "/api/lessons/**",
            "/api/exercises/*"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> {
                    auth.requestMatchers("/api/health", "/api/auth/csrf").permitAll();
                    auth.requestMatchers(HttpMethod.POST, "/api/exercises/*/reset",
                            "/api/topics/*/feynman/reset").hasRole("STUDENT");
                    // Scritture sulla definizione dei contenuti: solo admin. Le bozze, le esecuzioni
                    // (/exercises/{id}/draft, /runs) e le altre azioni restano aperte allo studente.
                    for (HttpMethod method : List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)) {
                        auth.requestMatchers(method, CONTENT_DEFINITIONS).hasRole("ADMIN");
                    }
                    // Coda delle proposte del coach: solo l'admin approva o rifiuta.
                    auth.requestMatchers("/api/proposals/**").hasRole("ADMIN");
                    auth.anyRequest().authenticated();
                })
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
        List<UserDetails> users = new ArrayList<>();
        users.add(User.withUsername(auth.username()).password(encoder.encode(auth.password())).roles("ADMIN").build());
        // L'account studente è facoltativo: senza password non viene creato.
        if (!isBlank(auth.studentPassword())) {
            if (isBlank(auth.studentUsername()) || auth.studentUsername().equals(auth.username())) {
                throw new IllegalStateException("CODEGYM_STUDENT_USERNAME deve essere valorizzato e diverso da CODEGYM_USERNAME");
            }
            users.add(User.withUsername(auth.studentUsername()).password(encoder.encode(auth.studentPassword())).roles("STUDENT").build());
        }
        return new InMemoryUserDetailsManager(users);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

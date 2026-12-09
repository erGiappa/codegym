package com.codegym.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint di supporto al login. Login e logout veri e propri sono gestiti da Spring Security
 * (vedi SecurityConfig).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** Forza l'emissione del cookie XSRF-TOKEN prima della prima richiesta POST. */
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }

    /** Utente corrente: 200 se la sessione è valida, 401 altrimenti. */
    @GetMapping("/me")
    public CurrentUser me(Authentication authentication) {
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring("ROLE_".length()))
                .findFirst()
                .orElse("NONE");
        return new CurrentUser(authentication.getName(), role);
    }

    /** Utente corrente e ruolo (ADMIN o STUDENT): il frontend lo usa per mostrare solo le azioni consentite. */
    public record CurrentUser(String username, String role) {
    }
}

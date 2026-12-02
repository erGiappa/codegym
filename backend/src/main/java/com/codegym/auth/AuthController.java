package com.codegym.auth;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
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
    public CurrentUser me(Principal principal) {
        return new CurrentUser(principal.getName());
    }

    public record CurrentUser(String username) {
    }
}

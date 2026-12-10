package com.codegym.common.security;

import org.springframework.security.core.Authentication;

/** Controlli sul ruolo dell'utente corrente. */
public final class Roles {

    private Roles() {
    }

    public static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}

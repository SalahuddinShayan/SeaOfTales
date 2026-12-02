package com.seaoftales.identity.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Provides a same-origin request that initializes the SPA's readable CSRF cookie. */
@RestController
@RequestMapping("/api/auth")
public class CsrfTokenController {

    @GetMapping("/csrf")
    public ResponseEntity<Void> initializeToken(CsrfToken csrfToken) {
        // Force token materialization. The configured CookieCsrfTokenRepository writes
        // the token to the XSRF-TOKEN response cookie; the session cookie stays HttpOnly.
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }
}

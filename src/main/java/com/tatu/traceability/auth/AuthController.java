package com.tatu.traceability.auth;

import com.tatu.traceability.auth.dto.LoginRequest;
import com.tatu.traceability.auth.dto.LoginResponse;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final LoginRateLimiter rateLimiter;

    public AuthController(AuthService authService, LoginRateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        ServletRequest peerRequest = httpRequest;
        while (peerRequest instanceof ServletRequestWrapper wrapper) {
            peerRequest = wrapper.getRequest();
        }
        try (LoginRateLimiter.Attempt attempt = rateLimiter.begin(peerRequest.getRemoteAddr())) {
            try {
                return ResponseEntity.ok(authService.login(request));
            } catch (BadCredentialsException ex) {
                attempt.failed();
                throw ex;
            }
        }
    }
}

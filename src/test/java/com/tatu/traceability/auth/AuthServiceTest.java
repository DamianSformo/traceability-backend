package com.tatu.traceability.auth;

import com.tatu.traceability.auth.dto.LoginRequest;
import com.tatu.traceability.auth.dto.LoginResponse;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    @Test
    void normalizesEmailAndIssuesBearerTokenForValidCredentials() {
        var users = mock(AppUserRepository.class);
        var encoder = mock(PasswordEncoder.class);
        var tokenService = mock(JwtTokenService.class);
        when(encoder.encode(anyString())).thenReturn("dummy-hash");

        var user = new AppUser("admin@example.com", "password-hash", AppRole.ADMIN);
        when(users.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("correct-password", "password-hash")).thenReturn(true);
        var expected = new LoginResponse("signed-token", "Bearer", 900);
        when(tokenService.issueToken(user)).thenReturn(expected);

        var service = new AuthService(users, encoder, tokenService);
        var actual = service.login(new LoginRequest(" ADMIN@Example.com ", "correct-password"));

        assertEquals(expected, actual);
        verify(users).findByEmailIgnoreCase("admin@example.com");
    }

    @Test
    void returnsSameAuthenticationFailureForUnknownEmail() {
        var users = mock(AppUserRepository.class);
        var encoder = mock(PasswordEncoder.class);
        var tokenService = mock(JwtTokenService.class);
        when(encoder.encode(anyString())).thenReturn("dummy-hash");
        when(users.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());
        when(encoder.matches("wrong-password", "dummy-hash")).thenReturn(false);

        var service = new AuthService(users, encoder, tokenService);

        assertThrows(BadCredentialsException.class,
                () -> service.login(new LoginRequest("unknown@example.com", "wrong-password")));
    }
}

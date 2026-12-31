package com.tatu.traceability.auth;

import com.tatu.traceability.auth.dto.LoginRequest;
import com.tatu.traceability.auth.dto.LoginResponse;
import com.tatu.traceability.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.filter.ForwardedHeaderFilter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class AuthControllerRateLimitTest {
    private static final String VALID = "{\"email\":\"user@example.com\",\"password\":\"password\"}";

    private MockMvc mvc(AuthService service, LoginRateLimiter limiter) {
        return standaloneSetup(new AuthController(service, limiter))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new ForwardedHeaderFilter())
                .build();
    }

    private org.springframework.test.web.servlet.ResultActions login(MockMvc mvc, String ip, String forwarded)
            throws Exception {
        return mvc.perform(post("/api/auth/login")
                .with(request -> {
                    request.setRemoteAddr(ip);
                    return request;
                })
                .header("X-Forwarded-For", forwarded)
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID));
    }

    @Test
    void marksFailedAuthenticationAndUsesPeerAddressInsteadOfForwardedHeader() throws Exception {
        var service = mock(AuthService.class);
        var limiter = mock(LoginRateLimiter.class);
        var attempt = mock(LoginRateLimiter.Attempt.class);
        when(limiter.begin(anyString())).thenReturn(attempt);
        when(service.login(any(LoginRequest.class))).thenThrow(new BadCredentialsException("bad"));

        login(mvc(service, limiter), "192.0.2.1", "198.51.100.10").andExpect(status().isUnauthorized());

        verify(limiter).begin("192.0.2.1");
        verify(attempt).failed();
        verify(attempt).close();
    }

    @Test
    void successfulAndNonCredentialErrorsDoNotMarkAttemptFailed() throws Exception {
        var service = mock(AuthService.class);
        var limiter = mock(LoginRateLimiter.class);
        var attempt = mock(LoginRateLimiter.Attempt.class);
        when(limiter.begin(anyString())).thenReturn(attempt);
        when(service.login(any(LoginRequest.class)))
                .thenThrow(new IllegalArgumentException("other error"))
                .thenReturn(new LoginResponse("token", "Bearer", 900));
        var mvc = mvc(service, limiter);

        login(mvc, "192.0.2.1", "198.51.100.10").andExpect(status().isBadRequest());
        login(mvc, "192.0.2.1", "198.51.100.10").andExpect(status().isOk());

        verify(attempt, never()).failed();
        verify(attempt, org.mockito.Mockito.times(2)).close();
    }

    @Test
    void invalidRequestsDoNotAcquireRateLimitSlot() throws Exception {
        var service = mock(AuthService.class);
        var limiter = mock(LoginRateLimiter.class);
        var mvc = mvc(service, limiter);

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verify(limiter, never()).begin(anyString());
        verify(service, never()).login(any(LoginRequest.class));
    }

    @Test
    void mapsRateLimitRejectionToTooManyRequests() throws Exception {
        var service = mock(AuthService.class);
        var limiter = mock(LoginRateLimiter.class);
        when(limiter.begin(anyString())).thenThrow(new LoginRateLimitException());

        login(mvc(service, limiter), "192.0.2.1", "198.51.100.10").andExpect(status().isTooManyRequests());

        verify(service, never()).login(any(LoginRequest.class));
    }
}

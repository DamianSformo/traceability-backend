package com.tatu.traceability.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityConfigTest {
    @Test
    void defaultProfileRedirectsHttpToHttps() throws Exception {
        try (var context = context()) {
            var response = request(context, "POST", "/api/auth/login");
            assertTrue(response.getStatus() >= 300 && response.getStatus() < 400);
            assertTrue(response.getRedirectedUrl().startsWith("https://"));
        }
    }

    @Test
    void devAllowsLocalHttpButStillProtectsOtherEndpoints() throws Exception {
        try (var context = context("dev")) {
            assertEquals(200, request(context, "POST", "/api/auth/login").getStatus());
            assertEquals(401, request(context, "GET", "/api/products").getStatus());
        }
    }

    @Test
    void prodRequiresHttpsEvenWhenDevIsAlsoActive() throws Exception {
        try (var context = context("dev", "prod")) {
            var response = request(context, "POST", "/api/auth/login");
            assertTrue(response.getStatus() >= 300 && response.getStatus() < 400);
            assertTrue(response.getRedirectedUrl().startsWith("https://"));
        }
    }

    private AnnotationConfigWebApplicationContext context(String... profiles) {
        var context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().setActiveProfiles(profiles);
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        boolean localDev = Arrays.asList(profiles).contains("dev") && !Arrays.asList(profiles).contains("prod");
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", Map.of(
                "app.auth.jwt.secret", Base64.getEncoder().encodeToString(secret),
                "app.auth.jwt.access-token-ttl", "PT15M",
                "app.auth.initial-admin.email", "test@example.com",
                "app.auth.initial-admin.password", "test-password",
                "app.security.require-https", Boolean.toString(!localDev),
                "app.cors.allowed-origin", "http://localhost:4200")));
        context.register(SecurityConfig.class);
        context.refresh();
        return context;
    }

    private MockHttpServletResponse request(AnnotationConfigWebApplicationContext context, String method, String path)
            throws Exception {
        var request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        var response = new MockHttpServletResponse();
        context.getBean(FilterChainProxy.class).doFilter(request, response, new MockFilterChain());
        return response;
    }
}

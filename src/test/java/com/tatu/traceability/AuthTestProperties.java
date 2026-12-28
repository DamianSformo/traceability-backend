package com.tatu.traceability;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.security.SecureRandom;
import java.util.Base64;

public abstract class AuthTestProperties {
    private static final String TEST_JWT_SECRET = randomBase64(32);
    private static final String TEST_ADMIN_PASSWORD = randomBase64(24);

    @DynamicPropertySource
    public static void authProperties(DynamicPropertyRegistry registry) {
        registry.add("app.auth.jwt.secret", () -> TEST_JWT_SECRET);
        registry.add("app.auth.initial-admin.email", () -> "test-admin@example.com");
        registry.add("app.auth.initial-admin.password", () -> TEST_ADMIN_PASSWORD);
        registry.add("app.cors.allowed-origin", () -> "http://localhost:5173");
    }

    private static String randomBase64(int byteCount) {
        byte[] value = new byte[byteCount];
        new SecureRandom().nextBytes(value);
        return Base64.getEncoder().encodeToString(value);
    }
}

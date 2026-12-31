package com.tatu.traceability.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class DatabaseLoginRateLimiterIntegrationTest extends com.tatu.traceability.AuthTestProperties {
    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("traceability")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private LoginRateLimiter limiter;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void clearRateLimitRows() {
        jdbcTemplate.update("DELETE FROM login_rate_limit_attempt");
        jdbcTemplate.update("DELETE FROM login_rate_limit_failure");
        jdbcTemplate.update("DELETE FROM login_rate_limit_address");
    }

    private static void fail(LoginRateLimiter limiter, String address) {
        try (LoginRateLimiter.Attempt attempt = limiter.begin(address)) {
            attempt.failed();
        }
    }

    @Test
    void sharesFailureLimitBetweenLimiterInstancesAndKeepsSuccessfulAttemptsFree() {
        LoginRateLimiter otherInstance =
                new DatabaseLoginRateLimiter(jdbcTemplate, new TransactionTemplate(transactionManager));
        try (LoginRateLimiter.Attempt ignored = limiter.begin("192.0.2.2")) {}
        for (int i = 0; i < 5; i++) {
            fail(limiter, "192.0.2.1");
        }

        assertThrows(LoginRateLimitException.class, () -> otherInstance.begin("192.0.2.1"));
        try (LoginRateLimiter.Attempt ignored = otherInstance.begin("192.0.2.2")) {}
    }

    @Test
    void expiresFailuresAfterTheRollingWindow() {
        String address = "192.0.2.3";
        for (int i = 0; i < 5; i++) {
            fail(limiter, address);
        }
        jdbcTemplate.update("""
                UPDATE login_rate_limit_failure
                SET failed_at = UTC_TIMESTAMP(6) - INTERVAL 16 MINUTE
                WHERE remote_address = ?
                """, address);

        try (LoginRateLimiter.Attempt ignored = limiter.begin(address)) {
            long failures = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM login_rate_limit_failure WHERE remote_address = ?
                    """, Long.class, address);
            assertEquals(0, failures);
        }
    }

    @Test
    void reservesNoMoreThanFiveConcurrentAttemptsAcrossInstances() throws Exception {
        LoginRateLimiter otherInstance =
                new DatabaseLoginRateLimiter(jdbcTemplate, new TransactionTemplate(transactionManager));
        var start = new CountDownLatch(1);
        var attempted = new CountDownLatch(20);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(20)) {
            var results = new ArrayList<java.util.concurrent.Future<Boolean>>();
            for (int i = 0; i < 20; i++) {
                LoginRateLimiter selectedLimiter = i % 2 == 0 ? limiter : otherInstance;
                results.add(executor.submit(() -> {
                    start.await();
                    LoginRateLimiter.Attempt attempt;
                    try {
                        attempt = selectedLimiter.begin("192.0.2.4");
                    } catch (LoginRateLimitException ex) {
                        attempted.countDown();
                        return false;
                    }
                    attempted.countDown();
                    try (attempt) {
                        if (!release.await(10, TimeUnit.SECONDS)) {
                            throw new AssertionError("Timed out waiting for release");
                        }
                        attempt.failed();
                    }
                    return true;
                }));
            }
            start.countDown();
            try {
                assertTrue(attempted.await(20, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
            int admitted = 0;
            for (var result : results) {
                if (result.get(20, TimeUnit.SECONDS)) {
                    admitted++;
                }
            }
            assertEquals(5, admitted);
        }
    }
}

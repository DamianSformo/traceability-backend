package com.tatu.traceability.auth;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginRateLimiterTest {
    private static void fail(LoginRateLimiter limiter, String address) {
        try (var attempt = limiter.begin(address)) {
            attempt.failed();
        }
    }

    @Test
    void enforcesRollingWindowSeparatelyForEachAddress() {
        var clock = new AtomicLong();
        var limiter = new LoginRateLimiter(clock::get, 10);
        fail(limiter, "a");
        clock.addAndGet(Duration.ofMinutes(1).toNanos());
        for (int i = 0; i < 4; i++) {
            fail(limiter, "a");
        }
        assertThrows(LoginRateLimitException.class, () -> limiter.begin("a"));
        assertDoesNotThrow(() -> limiter.begin("b").close());
        clock.addAndGet(Duration.ofMinutes(14).toNanos());
        fail(limiter, "a");
        assertThrows(LoginRateLimitException.class, () -> limiter.begin("a"));
        clock.addAndGet(Duration.ofMinutes(1).toNanos());
        assertDoesNotThrow(() -> limiter.begin("a").close());
    }

    @Test
    void successfulAttemptsDoNotEraseFailuresAndCapacityFailsClosedUntilExpiry() {
        var clock = new AtomicLong();
        var limiter = new LoginRateLimiter(clock::get, 1);
        fail(limiter, "a");
        limiter.begin("a").close();
        for (int i = 0; i < 4; i++) {
            fail(limiter, "a");
        }
        assertThrows(LoginRateLimitException.class, () -> limiter.begin("a"));
        assertThrows(LoginRateLimitException.class, () -> limiter.begin("b"));
        clock.addAndGet(Duration.ofMinutes(15).toNanos());
        assertDoesNotThrow(() -> limiter.begin("b").close());
    }

    @Test
    void concurrentRequestsReserveNoMoreThanFiveSlots() throws Exception {
        var limiter = new LoginRateLimiter(() -> 0L, 10);
        var start = new CountDownLatch(1);
        var attempted = new CountDownLatch(20);
        var release = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(20)) {
            var results = new ArrayList<java.util.concurrent.Future<Boolean>>();
            for (int i = 0; i < 20; i++) {
                results.add(executor.submit(() -> {
                    start.await();
                    LoginRateLimiter.Attempt attempt;
                    try {
                        attempt = limiter.begin("a");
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
                org.junit.jupiter.api.Assertions.assertTrue(attempted.await(10, TimeUnit.SECONDS));
            } finally {
                release.countDown();
            }
            int admitted = 0;
            for (var result : results) {
                if (result.get(10, TimeUnit.SECONDS)) {
                    admitted++;
                }
            }
            assertEquals(5, admitted);
            assertThrows(LoginRateLimitException.class, () -> limiter.begin("a"));
        }
    }
}

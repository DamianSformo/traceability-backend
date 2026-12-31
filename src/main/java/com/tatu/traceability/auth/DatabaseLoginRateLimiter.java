package com.tatu.traceability.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class DatabaseLoginRateLimiter implements LoginRateLimiter {
    private static final int MAX_FAILURES = 5;
    private static final int CLEANUP_INTERVAL = 256;
    private static final String ADDRESS_LOCK_SQL = """
            INSERT INTO login_rate_limit_address (remote_address, last_activity)
            VALUES (?, UTC_TIMESTAMP(6))
            ON DUPLICATE KEY UPDATE last_activity = UTC_TIMESTAMP(6)
            """;

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final AtomicInteger cleanupCounter = new AtomicInteger();

    public DatabaseLoginRateLimiter(JdbcTemplate jdbcTemplate, TransactionTemplate transactionTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public Attempt begin(String address) {
        String remoteAddress = Objects.requireNonNull(address, "Remote address is required");
        String attemptId = UUID.randomUUID().toString();
        cleanupExpiredRowsPeriodically();
        transactionTemplate.executeWithoutResult(status -> {
            lockAddress(remoteAddress);
            jdbcTemplate.update("""
                    DELETE FROM login_rate_limit_failure
                    WHERE remote_address = ?
                      AND failed_at <= UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                    """, remoteAddress);
            jdbcTemplate.update("""
                    DELETE FROM login_rate_limit_attempt
                    WHERE remote_address = ? AND expires_at <= UTC_TIMESTAMP(6)
                    """, remoteAddress);
            long failures = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM login_rate_limit_failure
                    WHERE remote_address = ?
                      AND failed_at > UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                    """, Long.class, remoteAddress);
            long inFlight = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*) FROM login_rate_limit_attempt
                    WHERE remote_address = ? AND expires_at > UTC_TIMESTAMP(6)
                    """, Long.class, remoteAddress);
            if (failures + inFlight >= MAX_FAILURES) {
                throw new LoginRateLimitException();
            }
            jdbcTemplate.update("""
                    INSERT INTO login_rate_limit_attempt (attempt_id, remote_address, expires_at)
                    VALUES (?, ?, UTC_TIMESTAMP(6) + INTERVAL 30 MINUTE)
                    """, attemptId, remoteAddress);
        });
        return new DatabaseAttempt(remoteAddress, attemptId);
    }

    private void lockAddress(String address) {
        jdbcTemplate.update(ADDRESS_LOCK_SQL, address);
        jdbcTemplate.queryForObject("""
                SELECT remote_address FROM login_rate_limit_address
                WHERE remote_address = ? FOR UPDATE
                """, String.class, address);
    }

    private void cleanupExpiredRowsPeriodically() {
        if (cleanupCounter.incrementAndGet() % CLEANUP_INTERVAL != 0) {
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.update("""
                    DELETE FROM login_rate_limit_address
                    WHERE last_activity <= UTC_TIMESTAMP(6) - INTERVAL 30 MINUTE
                      AND NOT EXISTS (
                          SELECT 1 FROM login_rate_limit_attempt a
                          WHERE a.remote_address = login_rate_limit_address.remote_address
                      )
                      AND NOT EXISTS (
                          SELECT 1 FROM login_rate_limit_failure f
                          WHERE f.remote_address = login_rate_limit_address.remote_address
                      )
                    """);
            jdbcTemplate.update("""
                    DELETE FROM login_rate_limit_attempt
                    WHERE expires_at <= UTC_TIMESTAMP(6)
                    """);
            jdbcTemplate.update("""
                    DELETE FROM login_rate_limit_failure
                    WHERE failed_at <= UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                    """);
        });
    }

    private final class DatabaseAttempt implements Attempt {
        private final String address;
        private final String attemptId;
        private boolean failed;
        private boolean closed;

        private DatabaseAttempt(String address, String attemptId) {
            this.address = address;
            this.attemptId = attemptId;
        }

        @Override
        public void failed() {
            failed = true;
        }

        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            transactionTemplate.executeWithoutResult(status -> {
                lockAddress(address);
                jdbcTemplate.update("DELETE FROM login_rate_limit_attempt WHERE attempt_id = ?", attemptId);
                if (failed) {
                    jdbcTemplate.update("""
                            INSERT INTO login_rate_limit_failure (remote_address, failed_at)
                            VALUES (?, UTC_TIMESTAMP(6))
                            """, address);
                }
                jdbcTemplate.update("""
                        DELETE FROM login_rate_limit_failure
                        WHERE remote_address = ?
                          AND failed_at <= UTC_TIMESTAMP(6) - INTERVAL 15 MINUTE
                        """, address);
                long failures = jdbcTemplate.queryForObject("""
                        SELECT COUNT(*) FROM login_rate_limit_failure WHERE remote_address = ?
                        """, Long.class, address);
                long inFlight = jdbcTemplate.queryForObject("""
                        SELECT COUNT(*) FROM login_rate_limit_attempt
                        WHERE remote_address = ? AND expires_at > UTC_TIMESTAMP(6)
                        """, Long.class, address);
                if (failures == 0 && inFlight == 0) {
                    jdbcTemplate.update("""
                            DELETE FROM login_rate_limit_address WHERE remote_address = ?
                            """, address);
                } else {
                    jdbcTemplate.update("""
                            UPDATE login_rate_limit_address
                            SET last_activity = UTC_TIMESTAMP(6)
                            WHERE remote_address = ?
                            """, address);
                }
            });
        }
    }
}

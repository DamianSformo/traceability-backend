CREATE TABLE login_rate_limit_address (
    remote_address VARCHAR(45) NOT NULL PRIMARY KEY,
    last_activity DATETIME(6) NOT NULL,
    INDEX idx_login_rate_limit_address_activity (last_activity)
);

CREATE TABLE login_rate_limit_attempt (
    attempt_id CHAR(36) NOT NULL PRIMARY KEY,
    remote_address VARCHAR(45) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    INDEX idx_login_rate_limit_attempt_address_expiry (remote_address, expires_at),
    INDEX idx_login_rate_limit_attempt_expiry (expires_at)
);

CREATE TABLE login_rate_limit_failure (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    remote_address VARCHAR(45) NOT NULL,
    failed_at DATETIME(6) NOT NULL,
    INDEX idx_login_rate_limit_failure_address_time (remote_address, failed_at),
    INDEX idx_login_rate_limit_failure_time (failed_at)
);

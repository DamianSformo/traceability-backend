package com.tatu.traceability.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        @Valid Jwt jwt,
        @Valid InitialAdmin initialAdmin
) {
    public record Jwt(
            @NotBlank String secret,
            @NotNull Duration accessTokenTtl
    ) {
    }

    public record InitialAdmin(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }
}

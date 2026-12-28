package com.tatu.traceability.auth;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class InitialAdminBootstrap implements ApplicationRunner {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties.InitialAdmin initialAdmin;

    public InitialAdminBootstrap(
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthProperties authProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialAdmin = authProperties.initialAdmin();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (initialAdmin.password().codePointCount(0, initialAdmin.password().length()) < 12
                || initialAdmin.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Initial admin password must have at least 12 characters and no more than 72 UTF-8 bytes");
        }
        if (userRepository.count() == 0) {
            String email = initialAdmin.email().trim().toLowerCase(Locale.ROOT);
            userRepository.save(new AppUser(
                    email,
                    passwordEncoder.encode(initialAdmin.password()),
                    AppRole.ADMIN
            ));
        }
    }
}

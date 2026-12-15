package com.ecoev.config;

import com.ecoev.entity.Role;
import com.ecoev.entity.User;
import com.ecoev.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.Locale;

/**
 * Development-only bootstrap configuration to promote a specific existing user to ADMIN.
 * Requires both the "dev" Spring profile (without "prod"/"production") and explicit opt-in
 * via {@code app.dev.admin-promotion.enabled=true}.
 */
@Slf4j
@Configuration
@Profile("dev & !prod & !production")
@ConditionalOnProperty(
        prefix = "app.dev.admin-promotion",
        name = "enabled",
        havingValue = "true",
        matchIfMissing = false
)
@RequiredArgsConstructor
public class DevAdminBootstrapConfig {

    private final UserRepository userRepository;
    private final Environment environment;

    @Value("${app.dev.admin-promotion.email:}")
    private String targetEmail;

    @Bean
    public CommandLineRunner promoteDevAdminRunner() {
        return args -> {
            boolean prodActive = Arrays.stream(environment.getActiveProfiles())
                    .map(p -> p.toLowerCase(Locale.ROOT))
                    .anyMatch(p -> p.equals("prod") || p.equals("production"));
            if (prodActive) {
                throw new IllegalStateException("Dev admin promotion must never run with a production profile");
            }

            if (targetEmail == null || targetEmail.isBlank()) {
                log.warn("Dev admin promotion skipped: app.dev.admin-promotion.email is blank");
                return;
            }

            String normalizedEmail = targetEmail.trim().toLowerCase(Locale.ROOT);
            userRepository.findByEmail(normalizedEmail).ifPresentOrElse(
                    user -> promoteIfNeeded(user, normalizedEmail),
                    () -> log.warn("Dev admin promotion skipped: no user found with email {}", normalizedEmail)
            );
        };
    }

    private void promoteIfNeeded(User user, String normalizedEmail) {
        if (user.getRole() == Role.ADMIN) {
            log.info("Dev admin promotion: user {} already has ADMIN role", normalizedEmail);
            return;
        }
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        log.info("Dev admin promotion: promoted user {} to ADMIN without modifying password", normalizedEmail);
    }
}

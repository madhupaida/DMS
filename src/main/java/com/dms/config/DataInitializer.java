package com.dms.config;

import com.dms.entity.User;
import com.dms.repository.UserRepository;
import com.dms.tenant.Tenant;
import com.dms.tenant.TenantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the default tenant and default admin user on first boot.
 * Multi-Tenant: all demo users are assigned to the "default" tenant.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // ── Seed default tenant ────────────────────────────────────────────────
        if (!tenantRepository.existsById("default")) {
            tenantRepository.save(Tenant.builder()
                    .id("default")
                    .name("Default Tenant")
                    .bucketPrefix("default-")
                    .defaultLocale("en")
                    .build());
            log.info("Default tenant created");
        }

        // ── Seed demo tenants ──────────────────────────────────────────────────
        if (!tenantRepository.existsById("acme")) {
            tenantRepository.save(Tenant.builder()
                    .id("acme").name("ACME Corp")
                    .bucketPrefix("acme-").defaultLocale("en").build());
        }
        if (!tenantRepository.existsById("globecorp")) {
            tenantRepository.save(Tenant.builder()
                    .id("globecorp").name("Globe Corp")
                    .bucketPrefix("globe-").defaultLocale("de").build());
        }

        // ── Seed admin user ────────────────────────────────────────────────────
        if (!userRepository.existsByUsernameAndTenantId("admin", "default")) {
            userRepository.save(User.builder()
                    .tenantId("default")
                    .username("admin")
                    .email("admin@dms.local")
                    .password(passwordEncoder.encode("admin123"))
                    .role(User.Role.SUPER_ADMIN)
                    .preferredLocale("en")
                    .build());
            log.info("Default admin user created (username=admin, password=admin123)");
        }

        if (!userRepository.existsByUsernameAndTenantId("user", "default")) {
            userRepository.save(User.builder()
                    .tenantId("default")
                    .username("user")
                    .email("user@dms.local")
                    .password(passwordEncoder.encode("user123"))
                    .role(User.Role.USER)
                    .preferredLocale("en")
                    .build());
            log.info("Default user created (username=user, password=user123)");
        }
    }
}

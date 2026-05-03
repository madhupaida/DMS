package com.dms.repository;

import com.dms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    /** Multi-Tenant: find by username within a specific tenant. */
    Optional<User> findByUsernameAndTenantId(String username, String tenantId);

    Optional<User> findByRefreshTokenAndTenantId(String refreshToken, String tenantId);

    boolean existsByUsernameAndTenantId(String username, String tenantId);

    /** Legacy lookup for Spring Security — used inside UserDetailsService. */
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<User> findByRefreshToken(String refreshToken);
}

package com.dms.service;

import com.dms.dto.*;
import com.dms.entity.User;
import com.dms.i18n.MessageService;
import com.dms.repository.UserRepository;
import com.dms.security.JwtService;
import com.dms.tenant.TenantContext;
import com.dms.tenant.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Auth service — Multi-Tenant aware.
 * Login / register are scoped to the current tenant from TenantContext.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final TenantService tenantService;
    private final MessageService messageService;

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));

        String tenantId = TenantContext.getTenant();
        User user = userRepository.findByUsernameAndTenantId(request.getUsername(), tenantId)
                .orElseThrow(() -> new RuntimeException(messageService.get("error.user.notfound", request.getUsername())));

        String accessToken  = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(refreshToken);
        userRepository.save(user);

        return buildResponse(accessToken, refreshToken, user);
    }

    public AuthResponse register(RegisterRequest request) {
        String tenantId = TenantContext.getTenant();
        if (userRepository.existsByUsernameAndTenantId(request.getUsername(), tenantId)) {
            throw new RuntimeException("Username already exists in this tenant");
        }

        User.Role role = User.Role.USER;
        if (request.getRole() != null) {
            try { role = User.Role.valueOf(request.getRole().toUpperCase()); } catch (Exception ignored) {}
        }

        // Validate that the tenant exists
        tenantService.resolveTenant(tenantId);

        User user = User.builder()
                .tenantId(tenantId)
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(role)
                .preferredLocale(request.getPreferredLocale() != null ? request.getPreferredLocale() : "en")
                .build();

        userRepository.save(user);
        log.info("Registered user '{}' in tenant '{}'", request.getUsername(), tenantId);

        String accessToken  = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(refreshToken);
        userRepository.save(user);

        return buildResponse(accessToken, refreshToken, user);
    }

    public AuthResponse refresh(String refreshToken) {
        User user = userRepository.findByRefreshToken(refreshToken)
                .orElseThrow(() -> new RuntimeException("Invalid refresh token"));

        String newAccessToken  = jwtService.generateAccessToken(user);
        String newRefreshToken = jwtService.generateRefreshToken(user);
        user.setRefreshToken(newRefreshToken);
        userRepository.save(user);

        return buildResponse(newAccessToken, newRefreshToken, user);
    }

    public void logout(String username) {
        String tenantId = TenantContext.getTenant();
        userRepository.findByUsernameAndTenantId(username, tenantId).ifPresent(user -> {
            user.setRefreshToken(null);
            userRepository.save(user);
        });
    }

    public User me(String username) {
        return userRepository.findByUsernameAndTenantId(username, TenantContext.getTenant())
                .orElseThrow(() -> new RuntimeException(messageService.get("error.user.notfound", username)));
    }

    private AuthResponse buildResponse(String accessToken, String refreshToken, User user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .username(user.getUsername())
                .role(user.getRole().name())
                .tenantId(user.getTenantId())
                .preferredLocale(user.getPreferredLocale())
                .build();
    }
}

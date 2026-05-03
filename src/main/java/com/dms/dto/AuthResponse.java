package com.dms.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private String username;
    private String role;
    private String tenantId;        // Multi-Tenant
    private String preferredLocale; // Multilingual
}

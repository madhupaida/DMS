package com.dms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RegisterRequest {
    @NotBlank private String username;
    @NotBlank @Size(min = 6) private String password;
    private String email;
    private String role;
    private String preferredLocale; // e.g. "en", "hi", "de", "fr", "ja"
}

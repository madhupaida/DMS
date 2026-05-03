package com.dms.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ApplicationResponse {
    private Long id;
    private String name;
    private String description;
    private String bucketName;
    private boolean active;
    private LocalDateTime createdAt;
}

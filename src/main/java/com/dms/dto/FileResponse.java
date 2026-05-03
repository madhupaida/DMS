package com.dms.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FileResponse {
    private String uuid;
    private String tenantId;           // Multi-Tenant: included in all responses
    private String originalName;
    private String fileExtension;
    private Long fileSize;
    private String fileSizeFormatted;
    private String contentType;
    private String bucketName;
    private String folderPath;
    private String applicationName;
    private String category;
    private String tag;
    private String entityType;
    private String uploadedBy;
    private boolean deleted;
    private boolean starred;
    private boolean pinned;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

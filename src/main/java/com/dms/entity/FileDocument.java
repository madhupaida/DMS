package com.dms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "file_documents", indexes = {
        @Index(name = "idx_fd_uuid",      columnList = "uuid"),
        @Index(name = "idx_fd_tenant",    columnList = "tenant_id"),
        @Index(name = "idx_fd_app",       columnList = "application_name"),
        @Index(name = "idx_fd_folder",    columnList = "folder_path"),
        @Index(name = "idx_fd_deleted",   columnList = "is_deleted"),
        @Index(name = "idx_fd_starred",   columnList = "is_starred"),
        @Index(name = "idx_fd_bucket",    columnList = "bucket_name"),
        @Index(name = "idx_fd_created",   columnList = "created_at"),
        @Index(name = "idx_fd_tenant_app",columnList = "tenant_id, application_name")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class FileDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    @Builder.Default
    private String uuid = UUID.randomUUID().toString();

    /** Multi-Tenant: every file is scoped to a tenant. */
    @Column(name = "tenant_id", nullable = false, length = 64)
    private String tenantId;

    @Column(name = "original_name")
    private String originalName;

    @Column(name = "stored_name")
    private String storedName;

    @Column(name = "file_extension")
    private String fileExtension;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_size_formatted")
    private String fileSizeFormatted;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "bucket_name", nullable = false)
    private String bucketName;

    @Column(name = "folder_path")
    private String folderPath;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "application_name")
    private String applicationName;

    @Column
    private String category;

    @Column
    private String tag;

    @Column(name = "entity_type")
    private String entityType;

    @Column(name = "uploaded_by")
    private String uploadedBy;

    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private boolean deleted = false;

    @Column(name = "is_starred", nullable = false)
    @Builder.Default
    private boolean starred = false;

    @Column(name = "is_pinned", nullable = false)
    @Builder.Default
    private boolean pinned = false;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (uuid == null) uuid = UUID.randomUUID().toString();
    }

    @PreUpdate
    protected void onUpdate() { updatedAt = LocalDateTime.now(); }
}

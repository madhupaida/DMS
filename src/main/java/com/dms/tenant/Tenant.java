package com.dms.tenant;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Tenant registry. Each tenant gets its own schema prefix and
 * isolated storage bucket namespace.
 */
@Entity
@Table(name = "tenants")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Tenant {

    @Id
    @Column(nullable = false, unique = true, length = 64)
    private String id;           // e.g. "acme", "globecorp"

    @Column(nullable = false)
    private String name;         // Display name

    @Column(name = "bucket_prefix", nullable = false)
    private String bucketPrefix; // e.g. "acme-" → buckets: acme-hr, acme-finance

    @Column(name = "default_locale", length = 10)
    @Builder.Default
    private String defaultLocale = "en";

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() { createdAt = LocalDateTime.now(); }
}

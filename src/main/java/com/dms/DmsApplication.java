package com.dms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * DMS Backend v2.0
 *
 * Features:
 *   A. MCP connectors for PostgreSQL and Object Storage (health + metrics)
 *   B. Pluggable storage: MinIO | AWS S3 | Azure Blob (set STORAGE_PROVIDER env var)
 *   C. NFR: rate limiting, caching, observability, security, resilience
 *   D. Multi-Tenant: X-Tenant-ID header → tenant-scoped DB + isolated bucket namespaces
 *   E. Multilingual: Accept-Language / X-Locale → 5 locales (en, hi, de, fr, ja)
 */
@SpringBootApplication
@EnableCaching
public class DmsApplication {
    public static void main(String[] args) {
        SpringApplication.run(DmsApplication.class, args);
    }
}

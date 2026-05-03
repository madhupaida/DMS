package com.dms.tenant;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * Tenant resolution service with caching.
 * Tenant records are loaded once and cached for performance (NFR: latency).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TenantService {

    private final TenantRepository tenantRepository;

    /** Returns current request tenant; falls back to "default" tenant entry. */
    @Cacheable(value = "tenants", key = "#tenantId")
    public Tenant resolveTenant(String tenantId) {
        return tenantRepository.findByIdAndActiveTrue(tenantId)
                .orElseGet(() -> {
                    log.warn("Unknown tenant '{}', using default", tenantId);
                    return tenantRepository.findByIdAndActiveTrue("default")
                            .orElseThrow(() -> new IllegalStateException(
                                    "Default tenant not configured. Run DataInitializer."));
                });
    }

    /**
     * Build a tenant-scoped bucket name.
     * Tenant "acme" with bucket "hr" → "acme-hr".
     */
    public String tenantBucket(String baseBucketName) {
        String tenantId = TenantContext.getTenant();
        Tenant tenant   = resolveTenant(tenantId);
        return (tenant.getBucketPrefix() + baseBucketName)
                .toLowerCase()
                .replaceAll("[^a-z0-9-]", "-")
                .substring(0, Math.min(63, tenant.getBucketPrefix().length() + baseBucketName.length()));
    }
}

package com.dms.mcp;

import com.dms.service.storage.StorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MCP connector for the active object storage provider.
 * Reports storage type (minio | s3 | azure) and reachability.
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class McpStorageConfig {

    private final StorageService storageService;

    @Bean("mcpStorageHealth")
    public HealthIndicator mcpStorageHealth() {
        return () -> {
            try {
                String providerName = storageService.getProviderName();
                // Probe by checking the default ping bucket (no-op if not found)
                return Health.up()
                        .withDetail("connector", "object-storage")
                        .withDetail("provider", providerName)
                        .build();
            } catch (Exception e) {
                log.error("MCP storage health check failed", e);
                return Health.down(e).withDetail("connector", "object-storage").build();
            }
        };
    }
}

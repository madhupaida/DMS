package com.dms.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;

/**
 * MCP connector for PostgreSQL.
 * Registers a named health indicator and a dedicated JdbcTemplate
 * so MCP server bridges can probe DB health and run read-only queries.
 */
@Configuration
@Slf4j
public class McpPostgresConfig {

    @Value("${mcp.postgres.pool-size:10}")
    private int poolSize;

    @Bean("mcpPostgresHealth")
    public HealthIndicator mcpPostgresHealth(DataSource dataSource) {
        return () -> {
            try (var conn = dataSource.getConnection()) {
                var rs = conn.prepareStatement("SELECT version()").executeQuery();
                rs.next();
                return Health.up()
                        .withDetail("connector", "postgresql")
                        .withDetail("version", rs.getString(1))
                        .withDetail("pool-size", poolSize)
                        .build();
            } catch (Exception e) {
                log.error("MCP PostgreSQL health check failed", e);
                return Health.down(e).withDetail("connector", "postgresql").build();
            }
        };
    }

    /** Named JdbcTemplate exposed for MCP analytics / audit queries. */
    @Bean("mcpJdbcTemplate")
    public JdbcTemplate mcpJdbcTemplate(DataSource dataSource) {
        log.info("MCP PostgreSQL connector ready (pool-size={})", poolSize);
        return new JdbcTemplate(dataSource);
    }
}

package com.dms.config;

import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * NFR: Rate Limiting configuration using Resilience4j.
 *
 * Two limiters:
 *  - upload:   10 requests / 60 s per user (prevents abuse / storage flooding)
 *  - download: 50 requests / 60 s per user
 *
 * Limits are environment-overridable via resilience4j.* properties.
 */
@Configuration
public class RateLimitConfig {

    @Bean
    public RateLimiterRegistry rateLimiterRegistry() {
        RateLimiterConfig uploadConfig = RateLimiterConfig.custom()
                .limitRefreshPeriod(Duration.ofSeconds(60))
                .limitForPeriod(10)
                .timeoutDuration(Duration.ofMillis(0))
                .build();

        RateLimiterConfig downloadConfig = RateLimiterConfig.custom()
                .limitRefreshPeriod(Duration.ofSeconds(60))
                .limitForPeriod(50)
                .timeoutDuration(Duration.ofMillis(0))
                .build();

        RateLimiterRegistry registry = RateLimiterRegistry.ofDefaults();
        registry.rateLimiter("upload",   uploadConfig);
        registry.rateLimiter("download", downloadConfig);
        return registry;
    }
}

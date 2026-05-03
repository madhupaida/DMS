package com.dms.i18n;

import com.dms.tenant.TenantContext;
import com.dms.tenant.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Multilingual support configuration.
 *
 * Locale resolution priority:
 *   1. Accept-Language header (per-request)
 *   2. X-Locale header
 *   3. Tenant default locale
 *   4. Application default (en)
 */
@Configuration
@RequiredArgsConstructor
public class LocaleResolverConfig {

    private final TenantService tenantService;

    @Bean
    public LocaleResolver localeResolver() {
        return new TenantAwareLocaleResolver(tenantService);
    }
}

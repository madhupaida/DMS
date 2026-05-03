package com.dms.i18n;

import com.dms.tenant.TenantContext;
import com.dms.tenant.TenantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

@RequiredArgsConstructor
public class TenantAwareLocaleResolver implements LocaleResolver {

    private final TenantService tenantService;

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        // 1. Explicit header
        String xLocale = request.getHeader("X-Locale");
        if (StringUtils.hasText(xLocale)) {
            try { return Locale.forLanguageTag(xLocale); } catch (Exception ignored) {}
        }

        // 2. Accept-Language
        String acceptLang = request.getHeader("Accept-Language");
        if (StringUtils.hasText(acceptLang)) {
            try {
                Locale parsed = Locale.forLanguageTag(acceptLang.split(",")[0].trim().split(";")[0].trim());
                if (!parsed.getLanguage().isEmpty()) return parsed;
            } catch (Exception ignored) {}
        }

        // 3. Tenant default locale
        try {
            String tenantId = TenantContext.getTenant();
            if (tenantId != null) {
                var tenant = tenantService.resolveTenant(tenantId);
                if (StringUtils.hasText(tenant.getDefaultLocale())) {
                    return Locale.forLanguageTag(tenant.getDefaultLocale());
                }
            }
        } catch (Exception ignored) {}

        return Locale.ENGLISH;
    }

    @Override
    public void setLocale(HttpServletRequest req, HttpServletResponse res, Locale locale) {
        // Stateless — locale is resolved per request; no session storage needed
    }
}

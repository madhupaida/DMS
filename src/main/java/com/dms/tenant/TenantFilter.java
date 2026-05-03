package com.dms.tenant;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;

/**
 * Servlet filter that resolves the tenant from the X-Tenant-ID header
 * and stores it in TenantContext for the duration of the request.
 *
 * Resolution order:
 *   1. X-Tenant-ID header
 *   2. tenant query param
 *   3. Subdomain of Host header (e.g. acme.dms.example.com → "acme")
 *   4. Falls back to "default" tenant
 */
@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class TenantFilter implements Filter {

    private static final String HEADER       = "X-Tenant-ID";
    private static final String PARAM        = "tenant";
    private static final String DEFAULT      = "default";

    private final TenantRepository tenantRepository;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        String tenantId = resolve(request);
        TenantContext.setTenant(tenantId);
        log.debug("Tenant resolved: {}", tenantId);
        try {
            chain.doFilter(req, res);
        } finally {
            TenantContext.clear();
        }
    }

    private String resolve(HttpServletRequest request) {
        // 1. Explicit header
        String header = request.getHeader(HEADER);
        if (StringUtils.hasText(header)) return sanitize(header);

        // 2. Query param
        String param = request.getParameter(PARAM);
        if (StringUtils.hasText(param)) return sanitize(param);

        // 3. Subdomain
        String host = request.getServerName();
        if (host != null && host.contains(".")) {
            String sub = host.split("\\.")[0];
            if (!sub.equals("www") && !sub.equals("api")) return sanitize(sub);
        }

        return DEFAULT;
    }

    private String sanitize(String raw) {
        // Only allow alphanumeric + hyphen; prevents path-traversal in bucket names
        return raw.toLowerCase().replaceAll("[^a-z0-9-]", "").substring(0, Math.min(raw.length(), 63));
    }
}

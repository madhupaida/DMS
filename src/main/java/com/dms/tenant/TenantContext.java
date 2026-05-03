package com.dms.tenant;

/**
 * Thread-local tenant identifier.
 * Set by TenantFilter on every inbound request; cleared after response.
 */
public final class TenantContext {

    private static final ThreadLocal<String> CURRENT = new InheritableThreadLocal<>();

    private TenantContext() {}

    public static void setTenant(String tenantId) { CURRENT.set(tenantId); }
    public static String getTenant()              { return CURRENT.get(); }
    public static void clear()                    { CURRENT.remove(); }
}

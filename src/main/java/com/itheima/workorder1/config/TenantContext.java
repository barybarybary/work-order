package com.itheima.workorder1.config;

/**
 * 租户上下文（ThreadLocal）
 * 由认证过滤器写入，Repository 隔离切面读取。
 * tenantId 为 null 表示平台管理员/无租户场景（隔离切面放行）。
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenantId(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_ID.get();
    }

    public static void clear() {
        TENANT_ID.remove();
    }
}

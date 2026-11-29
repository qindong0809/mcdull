package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 租户路由决策：一次调用同时返回授权结果与数据源。
 *
 * @param authorized 当前用户是否有权访问当前租户
 * @param dataSource 授权通过后的租户数据源；未授权或解析失败时为 null
 * @author dqcer
 */
public record TenantRoutingDecision(boolean authorized, DataSource dataSource) {

    /**
     * 租户数据源。
     *
     * @param key      路由 lookupKey，如 tenant_42
     * @param tenantId 租户 ID
     * @param url      JDBC URL
     * @param username 数据库账号
     * @param password 数据库密码（已解密，仅在运行时使用）
     */
    public record DataSource(String key,
                             Integer tenantId,
                             String url,
                             String username,
                             String password) {
    }
}

package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 租户路由决策：一次调用同时返回授权结果、隔离模式与数据源。
 *
 * <p>隔离模式用 code 传递而非枚举，与 {@code platform_tenant.isolation_mode tinyint}
 * 及 {@code TenantIsolationMode} 对齐，避免 spi 依赖 base 而打破原子层零内部依赖。
 *
 * @param authorized     当前用户是否有权访问当前租户
 * @param dataSource     授权通过后的租户数据源；未授权或解析失败时为 null
 * @param isolationMode  隔离模式 code：1=独立库(DATABASE)，2=共享库-行隔离(ROW)
 * @author dqcer
 */
public record TenantRoutingDecision(boolean authorized, DataSource dataSource, Integer isolationMode) {

    /** 独立库模式 code，与 TenantIsolationMode.DATABASE 一致 */
    public static final int ISOLATION_DATABASE = 1;
    /** 共享库行隔离模式 code，与 TenantIsolationMode.ROW 一致 */
    public static final int ISOLATION_ROW = 2;
    /** 共享库行隔离模式下所有 ROW 租户共用的路由 lookupKey */
    public static final String ROW_SHARED_KEY = "row_shared";

    /**
     * 兼容存量两参调用：未声明隔离模式时默认独立库（现网唯一启用的模式）。
     */
    public TenantRoutingDecision(boolean authorized, DataSource dataSource) {
        this(authorized, dataSource, ISOLATION_DATABASE);
    }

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

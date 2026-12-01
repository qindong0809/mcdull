package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 租户路由解析 SPI。
 * <p>
 * Provider: 业务侧（system-starter 的 Feign 适配器），一次完成授权判断与数据源解析。
 * Consumer: starter-mysql 的 DynamicDatasourceInterceptor。
 * <p>
 * 未配置实现时返回 NOOP，框架据此不做租户级切库。
 *
 * @author dqcer
 */
public interface TenantDataSourceResolver {

    /**
     * 是否启用租户路由解析。
     * <p>
     * NOOP 返回 false；真实 provider 使用默认 true。
     */
    default boolean enabled() {
        return true;
    }

    /** 未配置实现时的空实现：不启用租户路由，误用 resolveRouting 直接暴露错误 */
    TenantDataSourceResolver NOOP = new TenantDataSourceResolver() {
        @Override
        public boolean enabled() {
            return false;
        }

        @Override
        public TenantRoutingDecision resolveRouting(String userId,
                                                    Integer tenantId,
                                                    Boolean administratorFlag) {
            throw new IllegalStateException("NOOP resolver must not be used");
        }
    };

    /**
     * 一次完成「用户是否有权访问租户」与「租户数据源解析」。
     *
     * @param userId            已认证用户 ID（来自服务端会话）
     * @param tenantId          请求选择的租户 ID
     * @param administratorFlag 管理员标记，为 true 时跳过租户授权集合判断
     * @return 路由决策，任何失败都必须 fail-closed
     */
    TenantRoutingDecision resolveRouting(String userId,
                                         Integer tenantId,
                                         Boolean administratorFlag);
}

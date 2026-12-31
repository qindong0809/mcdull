package io.gitee.dqcer.mcdull.framework.spi.datasource;

import java.util.Map;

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

        @Override
        public     Map<Integer, TenantRoutingDecision> resolveForTasks(String applicationCode) {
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

    /**
     * 后台任务批量解析：按应用编码发现租户并返回可用数据源。
     *
     * <p>与请求侧 {@link #resolveRouting} 分离：任务无用户身份，不做用户-租户授权判断；
     * 租户发现、appCode 过滤、数据源解析由 provider 一次完成。
     * 返回的 Map 中只包含可用租户，调用方按 tenantId 遍历执行。</p>
     *
     * @param applicationCode 调用方应用编码；为空表示不过滤
     * @return tenantId → 路由决策（仅含可用租户）
     */
    default Map<Integer, TenantRoutingDecision> resolveForTasks(String applicationCode) {
        throw new UnsupportedOperationException("batch task datasource resolution not supported by this resolver");
    }

    /**
     * 内部可信通道单租户解析：仅按 tenantId 解析数据源，不做用户-租户授权判断。
     *
     * <p>供 Same-Token 认证的内部回调使用（无用户登录态）。调用方必须已通过内部信任校验，
     * 任何解析失败都 fail-closed。与 {@link #resolveForTasks} 的区别是单租户、不按 appCode 发现。</p>
     *
     * @param tenantId 目标租户 ID
     * @return 路由决策（含隔离模式与数据源），失败时抛异常
     */
    default TenantRoutingDecision resolveForInternal(Integer tenantId) {
        throw new UnsupportedOperationException("internal datasource resolution not supported by this resolver");
    }
}

package io.gitee.dqcer.mcdull.framework.base.storage;

import io.gitee.dqcer.mcdull.framework.base.constants.SymbolConstants;

/**
 * 租户级缓存 / 锁 / 限流 key 的唯一构造入口。
 *
 * <p>共享 Redis 下，平台级共享数据（系统配置、字典、i18n、权限快照、登录限流）保持全局 key，
 * 无需隔离；只有承载租户业务数据的缓存与分布式锁才应通过本类加租户维度。</p>
 *
 * <p>与 {@link TenantContext} 同源且 fail-closed：无上下文时拒绝构造，禁止生成退化为
 * {@code t:0:*} 的 key，避免共享 Redis 下跨租户碰撞。</p>
 *
 * @author dqcer
 */
public final class TenantScopedKey {

    private static final String PREFIX = "t" + SymbolConstants.MH;

    private TenantScopedKey() {
    }

    /**
     * 为租户级业务 key 加租户维度，返回 {@code t:{tenantId}:{key}}。
     *
     * @param key 业务 key（不得为空）
     * @return 带租户维度的完整 key
     */
    public static String scoped(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("tenant scoped key must not be blank");
        }
        return PREFIX + TenantContext.currentTenantId() + SymbolConstants.MH + key;
    }
}

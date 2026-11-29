package io.gitee.dqcer.mcdull.system.provider.web.manager;

import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 统一缓存清理，供所有租户状态/用户变更入口调用。
 *
 * @author dqcer
 */
@Component
public class TenantCacheEvictManager {

    private static final String TENANT_INIT_CACHE_MARKER = "tenant:init:";
    private static final String ROUTE_CACHE_MARKER = "tenant:route:";

    @Resource
    private ICache cache;

    /** 租户或数据源变更：清租户级缓存、任务缓存及相关用户的路由决策缓存 */
    public void clearTenant(Integer tenantId, Collection<Integer> userIds) {
        if (tenantId == null || tenantId <= 0) {
            return;
        }
        cache.evictPrefixed(TENANT_INIT_CACHE_MARKER + tenantId);

        List<String> routeKeys = new ArrayList<>();
        for (String key : routeKeys()) {
            String[] parts = routeParts(key);
            if (parts != null && parts.length >= 3 && tenantId.toString().equals(parts[1])) {
                routeKeys.add(key);
            }
        }
        deleteRouteKeys(routeKeys);

        if (userIds != null) {
            userIds.forEach(this::clearUser);
        }
    }

    /** 用户授权变更：清该用户所有租户的路由决策缓存 */
    public void clearUser(Integer userId) {
        if (userId == null) {
            return;
        }
        List<String> routeKeys = new ArrayList<>();
        for (String key : routeKeys()) {
            String[] parts = routeParts(key);
            if (parts != null && parts.length >= 3 && userId.toString().equals(parts[0])) {
                routeKeys.add(key);
            }
        }
        deleteRouteKeys(routeKeys);
    }

    /** 初始化任务状态变更 */
    public void clearTask(String taskNo) {
        if (taskNo == null || taskNo.isBlank()) {
            return;
        }
        cache.evictPrefixed(TENANT_INIT_CACHE_MARKER + taskNo);
    }

    /** 全量清理：登出、密钥轮换等场景 */
    public void clearAll() {
        deleteRawKeys(cache.keysByPrefix("*" + TENANT_INIT_CACHE_MARKER));
        deleteRouteKeys(routeKeys());
    }

    private Collection<String> routeKeys() {
        // putPrefixed 写入的 key 带应用前缀，这里用通配扫描原始 key
        return cache.keysByPrefix("*" + ROUTE_CACHE_MARKER);
    }

    private String[] routeParts(String rawKey) {
        int index = rawKey == null ? -1 : rawKey.indexOf(ROUTE_CACHE_MARKER);
        if (index < 0) {
            return null;
        }
        return rawKey.substring(index + ROUTE_CACHE_MARKER.length()).split(":");
    }

    private void deleteRouteKeys(Collection<String> keys) {
        deleteRawKeys(keys);
    }

    private void deleteRawKeys(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return;
        }
        cache.delete(keys.toArray(String[]::new));
    }
}

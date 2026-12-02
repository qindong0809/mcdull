package io.gitee.dqcer.mcdull.system.core.config.constants;

/**
 * 缓存常量
 *
 * @author dqcer
 * @since 2022/12/24
 */
public final class CacheConstants {

    /**
     * 业务缓存名称。所有 @Cacheable / @CacheEvict 统一由 RedisCacheManager 落到 Redis，
     * 不再保留历史本地 Caffeine 缓存名。
     */
    public static final String BUSINESS_CACHE = "businessCache";

    /**
     * Spring Cache 默认 key 前缀分隔符：Redis 原始 key 为 businessCache::xxx
     */
    public static final String CACHE_KEY_PREFIX_SEPARATOR = "::";

    /**
     * 当前用户信息（含菜单）缓存 key。key 名中的 role:list 为历史遗留命名。
     */
    public static final String CURRENT_USER_MENU_CACHE_KEY = "current:user:{}:app:{}:tenant:{}:v2:role:list";

    /**
     * 当前用户信息（含菜单）缓存 key 前缀，用于按用户批量清理所有 app/tenant 组合。
     */
    public static final String CURRENT_USER_MENU_CACHE_PREFIX = "current:user:{}:app:";

    /**
     * 码表缓存
     */
    public static final String DICT_LIST = "mcdull:uac:dict_key:{}:dict_value";
    public static final Long DICT_EXPIRE = 60 * 60 * 24L;
}

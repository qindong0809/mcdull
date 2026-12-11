package io.gitee.dqcer.mcdull.system.core.config.captcha;

import cloud.tianai.captcha.cache.CacheStore;
import cloud.tianai.captcha.common.AnyMap;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 行为验证码缓存适配器：把 tianai 的 CacheStore 桥接到框架 ICache(Redis)。
 *
 * <p>放在 system-core 而非引入 starter，是为了遵守「starter 只能被 bootstrap 引入」的依赖铁律；
 * 这里只依赖 framework 的 ICache 契约，不引入任何运行时装配。</p>
 *
 * <p>统一以 JSON 字符串存储，避免 Redisson 的受限多态白名单限制。</p>
 */
@Component
public class CaptchaCacheStore implements CacheStore {

    private static final String INCR_KEY = "___incr___";
    private static final TypeReference<AnyMap> ANY_MAP_TYPE = new TypeReference<>() {
    };

    @Resource
    private ICache cache;

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public AnyMap getCache(String key) {
        String json = cache.get(key);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ANY_MAP_TYPE);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public AnyMap getAndRemoveCache(String key) {
        AnyMap value = getCache(key);
        cache.delete(key);
        return value;
    }

    @Override
    public boolean setCache(String key, AnyMap data, Long expire, TimeUnit timeUnit) {
        try {
            long seconds = Math.max(1L, timeUnit.toSeconds(expire));
            cache.set(key, objectMapper.writeValueAsString(data), seconds);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public Long incr(String key, long delta, Long expire, TimeUnit timeUnit) {
        AnyMap data = getAndRemoveCache(key);
        Long value = data == null ? 0L : data.getLong(INCR_KEY);
        if (value == null) {
            value = 0L;
        }
        value += delta;
        setCache(key, AnyMap.of(Map.of(INCR_KEY, value)), expire, timeUnit);
        return value;
    }

    @Override
    public Long getLong(String key) {
        AnyMap data = getCache(key);
        if (data == null) {
            return null;
        }
        return data.getLong(INCR_KEY);
    }

    @Override
    public void close() {
        // ICache 由容器统一管理，无独立资源可释放
    }
}

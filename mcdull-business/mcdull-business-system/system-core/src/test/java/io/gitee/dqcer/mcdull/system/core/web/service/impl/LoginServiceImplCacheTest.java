package io.gitee.dqcer.mcdull.system.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LoginServiceImplCacheTest {

    private LoginServiceImpl service;
    private ICache redissonCache;

    @BeforeEach
    void setUp() {
        service = new LoginServiceImpl();
        redissonCache = mock(ICache.class);
        ReflectionTestUtils.setField(service, "redissonCache", redissonCache);
    }

    @Test
    void clearsAllMenuCacheKeysOfCurrentUser() {
        Set<String> keys = new LinkedHashSet<>();
        keys.add("businessCache::current:user:7:app:all:tenant:0:v2:role:list");
        keys.add("businessCache::current:user:7:app:workflow:tenant:12:v2:role:list");
        when(redissonCache.keysByPrefix("businessCache::current:user:7:app:")).thenReturn(keys);

        service.clearUserMenuCache(7);

        verify(redissonCache).keysByPrefix("businessCache::current:user:7:app:");
        ArgumentCaptor<String[]> captor = ArgumentCaptor.forClass(String[].class);
        verify(redissonCache).delete(captor.capture());
        assertArrayEquals(keys.toArray(String[]::new), captor.getValue());
    }

    @Test
    void doesNotDeleteWhenNoCachedKey() {
        when(redissonCache.keysByPrefix("businessCache::current:user:7:app:")).thenReturn(Set.of());

        service.clearUserMenuCache(7);

        verify(redissonCache, never()).delete(any(String[].class));
    }

    @Test
    void invalidUserIdDoesNotScanCache() {
        service.clearUserMenuCache(null);
        service.clearUserMenuCache(0);

        verify(redissonCache, never()).keysByPrefix(anyString());
    }

    @Test
    void cacheFailureDoesNotBreakLogin() {
        when(redissonCache.keysByPrefix(anyString())).thenThrow(new RuntimeException("redis down"));

        assertDoesNotThrow(() -> service.clearUserMenuCache(7));
    }
}

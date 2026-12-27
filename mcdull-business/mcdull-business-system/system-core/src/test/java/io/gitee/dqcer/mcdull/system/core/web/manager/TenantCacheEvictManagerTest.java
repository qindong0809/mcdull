package io.gitee.dqcer.mcdull.system.core.web.manager;

import io.gitee.dqcer.mcdull.framework.redis.cache.ICache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TenantCacheEvictManagerTest {

    private TenantCacheEvictManager manager;

    private ICache cache;

    @BeforeEach
    void setUp() {
        manager = new TenantCacheEvictManager();
        cache = mock(ICache.class);
        ReflectionTestUtils.setField(manager, "cache", cache);
        when(cache.keysByPrefix(anyString())).thenReturn(Set.of());
    }

    @Test
    void clearUserEvictsMenuCacheKeys() {
        Set<String> menuKeys = new LinkedHashSet<>();
        menuKeys.add("businessCache::current:user:7:app:all:tenant:12:selected-role:1:v3:role:list");
        menuKeys.add("businessCache::current:user:7:app:ticket:tenant:12:selected-role:1:v3:role:list");
        when(cache.keysByPrefix("businessCache::current:user:7:app:")).thenReturn(menuKeys);

        manager.clearUser(7);

        verify(cache).keysByPrefix("businessCache::current:user:7:app:");
        ArgumentCaptor<String[]> captor = ArgumentCaptor.forClass(String[].class);
        verify(cache).delete(captor.capture());
        assertArrayEquals(menuKeys.toArray(String[]::new), captor.getValue());
    }

    @Test
    void clearTenantEvictsMenuCacheOfAllTenantUsers() {
        Set<String> user7Keys = Set.of("businessCache::current:user:7:app:all:tenant:12:selected-role:1:v3:role:list");
        Set<String> user8Keys = Set.of("businessCache::current:user:8:app:all:tenant:12:selected-role:1:v3:role:list");
        when(cache.keysByPrefix("businessCache::current:user:7:app:")).thenReturn(user7Keys);
        when(cache.keysByPrefix("businessCache::current:user:8:app:")).thenReturn(user8Keys);

        manager.clearTenant(12, List.of(7, 8));

        verify(cache).keysByPrefix("businessCache::current:user:7:app:");
        verify(cache).keysByPrefix("businessCache::current:user:8:app:");
        verify(cache).delete(user7Keys.toArray(String[]::new));
        verify(cache).delete(user8Keys.toArray(String[]::new));
        verify(cache, times(2)).delete(any(String[].class));
    }

    @Test
    void menuCacheFailureDoesNotBreakEviction() {
        when(cache.keysByPrefix("businessCache::current:user:7:app:"))
                .thenThrow(new RuntimeException("redis down"));

        assertDoesNotThrow(() -> manager.clearUser(7));
        verify(cache, never()).delete(any(String[].class));
    }
}

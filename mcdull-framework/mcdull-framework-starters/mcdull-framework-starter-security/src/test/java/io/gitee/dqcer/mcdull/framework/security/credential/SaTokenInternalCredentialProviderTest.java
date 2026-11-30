package io.gitee.dqcer.mcdull.framework.security.credential;

import cn.dev33.satoken.same.SaSameUtil;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Same-Token 凭证提供者：本地缓存窗口、禁用与空值降级。
 */
class SaTokenInternalCredentialProviderTest {

    private final AtomicLong clock = new AtomicLong(1_000L);
    private final AtomicInteger tokenCalls = new AtomicInteger();

    @Test
    void cachesTokenWithinWindow() {
        SaTokenInternalCredentialProvider provider = provider(true, () -> "token-" + tokenCalls.incrementAndGet());

        assertEquals("token-1", provider.credential());
        assertEquals("token-1", provider.credential());
        assertEquals("token-1", provider.credential());
        assertEquals(1, tokenCalls.get(), "窗口内只允许读取一次凭证，避免每次 RPC 打一次 Redis");
    }

    @Test
    void refreshesTokenAfterWindow() {
        SaTokenInternalCredentialProvider provider = provider(true, () -> "token-" + tokenCalls.incrementAndGet());
        assertEquals("token-1", provider.credential());

        clock.addAndGet(SaTokenInternalCredentialProvider.CACHE_MILLIS + 1);

        assertEquals("token-2", provider.credential());
        assertEquals(2, tokenCalls.get());
    }

    @Test
    void disabledProviderReturnsNothing() {
        SaTokenInternalCredentialProvider provider = provider(false, () -> {
            tokenCalls.incrementAndGet();
            return "token";
        });

        assertFalse(provider.enabled());
        assertNull(provider.credential());
        assertEquals(0, tokenCalls.get(), "禁用时不应访问凭证源");
    }

    @Test
    void missingTokenIsNotCached() {
        AtomicInteger calls = new AtomicInteger();
        SaTokenInternalCredentialProvider provider = provider(true,
                () -> calls.incrementAndGet() == 1 ? null : "token-later");

        assertNull(provider.credential());
        assertEquals("token-later", provider.credential(), "空结果不能进入缓存，否则恢复后要等一个窗口");
    }

    @Test
    void exposesSameTokenHeaderName() {
        assertEquals(SaSameUtil.SAME_TOKEN, provider(true, () -> "t").headerName());
    }

    @Test
    void enabledReflectsConfiguration() {
        assertTrue(provider(true, () -> "t").enabled());
    }

    private SaTokenInternalCredentialProvider provider(boolean enabled, java.util.function.Supplier<String> supplier) {
        return new SaTokenInternalCredentialProvider(enabled, supplier, clock::get);
    }
}

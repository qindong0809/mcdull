package io.gitee.dqcer.mcdull.framework.security.credential;

import cn.dev33.satoken.same.SaSameUtil;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;

import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * 基于 Sa-Token Same-Token 的内部凭证提供者。
 *
 * <p>Same-Token 是低频轮换的共享凭证（由 Sa-Token 定时刷新），而内部 RPC 是高频调用；
 * 若每次调用都读一次 Redis，热点链路（鉴权、租户解析、字典翻译）会放大成等量的 Redis 读。
 * 因此这里做 60 秒本地缓存：把读放大压到常数级，代价是凭证轮换后最多 60 秒的陈旧窗口
 * （接收方校验失败会得到 401，自愈，不会误放行）。
 *
 * @author dqcer
 */
public class SaTokenInternalCredentialProvider implements InternalCredentialProvider {

    /** 本地缓存时长：远小于 Same-Token 的轮换周期，又能覆盖高频调用 */
    static final long CACHE_MILLIS = 60_000L;

    private final boolean enabled;
    private final Supplier<String> tokenSupplier;
    private final LongSupplier clock;

    private volatile String cached;
    private volatile long cachedAt;

    public SaTokenInternalCredentialProvider(boolean enabled, Supplier<String> tokenSupplier) {
        this(enabled, tokenSupplier, System::currentTimeMillis);
    }

    SaTokenInternalCredentialProvider(boolean enabled, Supplier<String> tokenSupplier, LongSupplier clock) {
        this.enabled = enabled;
        this.tokenSupplier = tokenSupplier;
        this.clock = clock;
    }

    @Override
    public boolean enabled() {
        return enabled;
    }

    @Override
    public String headerName() {
        return SaSameUtil.SAME_TOKEN;
    }

    @Override
    public String credential() {
        if (!enabled) {
            return null;
        }
        long now = clock.getAsLong();
        String token = cached;
        if (isFresh(token, now)) {
            return token;
        }
        synchronized (this) {
            now = clock.getAsLong();
            if (isFresh(cached, now)) {
                return cached;
            }
            String fresh = tokenSupplier.get();
            if (fresh == null || fresh.isEmpty()) {
                return null;
            }
            cached = fresh;
            cachedAt = now;
            return fresh;
        }
    }

    private boolean isFresh(String token, long now) {
        return token != null && now - cachedAt < CACHE_MILLIS;
    }
}

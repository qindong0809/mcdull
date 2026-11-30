package io.gitee.dqcer.mcdull.framework.feign.credential;

import feign.RequestTemplate;
import io.gitee.dqcer.mcdull.framework.spi.security.InternalCredentialProvider;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 内部凭证拦截器：作用域（只对 /inner）+ 覆盖语义（防伪造）+ 缺失降级。
 */
class InternalCredentialInterceptorTest {

    private static final String HEADER = "Sa-Token-Same-Token";

    @Test
    void injectsCredentialForPurePathTemplate() {
        InternalCredentialInterceptor interceptor = interceptor(provider(true, "token-value", HEADER));
        RequestTemplate template = new RequestTemplate().uri("/inner/system/user/by-id/list");

        interceptor.apply(template);

        assertEquals("token-value", single(template, HEADER));
    }

    @Test
    void injectsCredentialWhenTargetIsSet() {
        // 真实形态：拦截器执行时 target 已设置，path() 返回完整 URL
        InternalCredentialInterceptor interceptor = interceptor(provider(true, "token-value", HEADER));
        RequestTemplate template = new RequestTemplate();
        template.target("http://system-bootstrap");
        template.uri("/inner/system/user/by-id/list");

        interceptor.apply(template);

        assertEquals("token-value", single(template, HEADER));
    }

    @Test
    void doesNotLeakCredentialToExternalTarget() {
        InternalCredentialInterceptor interceptor = interceptor(provider(true, "token-value", HEADER));
        RequestTemplate external = new RequestTemplate();
        external.target("https://third-party.example.com");
        external.uri("/api/v1/orders");

        interceptor.apply(external);

        assertTrue(external.headers().getOrDefault(HEADER, java.util.List.of()).isEmpty(),
                "内部凭证绝不能发给非 /inner 目标");
    }

    @Test
    void doesNotTreatLookalikePathAsInternal() {
        InternalCredentialInterceptor interceptor = interceptor(provider(true, "token-value", HEADER));
        RequestTemplate template = new RequestTemplate().uri("/innerx/foo");

        interceptor.apply(template);

        assertTrue(template.headers().getOrDefault(HEADER, java.util.List.of()).isEmpty());
    }

    @Test
    void overwritesSpoofedHeader() {
        InternalCredentialInterceptor interceptor = interceptor(provider(true, "trusted", HEADER));
        RequestTemplate template = new RequestTemplate().uri("/inner/system/user/1");
        template.header(HEADER, "forged");

        interceptor.apply(template);

        Collection<String> values = template.headers().get(HEADER);
        assertEquals(1, values.size(), "必须删除伪造值，而不是追加");
        assertEquals("trusted", values.iterator().next());
    }

    @Test
    void skipsWhenProviderAbsent() {
        InternalCredentialInterceptor interceptor = interceptor(null);
        RequestTemplate template = new RequestTemplate().uri("/inner/system/user/1");

        interceptor.apply(template);

        assertNull(template.headers().get(HEADER));
    }

    @Test
    void skipsWhenProviderDisabled() {
        InternalCredentialInterceptor interceptor = interceptor(provider(false, "token-value", HEADER));
        RequestTemplate template = new RequestTemplate().uri("/inner/system/user/1");

        interceptor.apply(template);

        assertNull(template.headers().get(HEADER));
    }

    @Test
    void skipsWhenCredentialMissing() {
        InternalCredentialInterceptor interceptor = interceptor(provider(true, null, HEADER));
        RequestTemplate template = new RequestTemplate().uri("/inner/system/user/1");

        interceptor.apply(template);

        assertNull(template.headers().get(HEADER), "取不到凭证时不能发送空头");
    }

    @Test
    void extractsPathFromBothTemplateShapes() {
        assertEquals("/inner/a", InternalCredentialInterceptor.toPath("/inner/a"));
        assertEquals("/inner/a", InternalCredentialInterceptor.toPath("http://svc/inner/a"));
        assertEquals("/", InternalCredentialInterceptor.toPath("http://svc"));
        assertNull(InternalCredentialInterceptor.toPath(null));
        assertNull(InternalCredentialInterceptor.toPath(""));
        assertFalse(InternalCredentialInterceptor.toPath("http://svc/outer").startsWith("/inner"));
    }

    private InternalCredentialInterceptor interceptor(InternalCredentialProvider provider) {
        return new InternalCredentialInterceptor(() -> provider);
    }

    private InternalCredentialProvider provider(boolean enabled, String credential, String headerName) {
        return new InternalCredentialProvider() {
            @Override
            public boolean enabled() {
                return enabled;
            }

            @Override
            public String headerName() {
                return headerName;
            }

            @Override
            public String credential() {
                return credential;
            }
        };
    }

    private String single(RequestTemplate template, String header) {
        Collection<String> values = template.headers().get(header);
        assertEquals(1, values.size());
        return values.iterator().next();
    }
}

package io.gitee.dqcer.mcdull.framework.feign.context;

import feign.RequestTemplate;
import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 上下文透传拦截器：请求标识的生成、复用与不覆盖语义。
 */
class FeignContextPropagationInterceptorTest {

    private final FeignContextPropagationInterceptor interceptor = new FeignContextPropagationInterceptor();

    @AfterEach
    void clearContext() {
        UserContextHolder.clearSession();
    }

    @Test
    void generatesRequestIdWhenAbsent() {
        RequestTemplate template = new RequestTemplate().uri("/inner/workflow/v1/approvals/start");

        interceptor.apply(template);

        String requestId = single(template, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER);
        assertTrue(requestId != null && !requestId.isEmpty());
    }

    @Test
    void reusesRequestIdOnTemplateRetry() {
        RequestTemplate template = new RequestTemplate().uri("/inner/workflow/v1/approvals/start");

        interceptor.apply(template);
        String first = single(template, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER);
        interceptor.apply(template);
        String second = single(template, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER);

        assertEquals(first, second);
    }

    @Test
    void doesNotOverrideCallerRequestId() {
        RequestTemplate template = new RequestTemplate().uri("/inner/workflow/v1/approvals/start");
        template.header(HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER, "caller-request-id");

        interceptor.apply(template);

        assertEquals("caller-request-id", single(template, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER));
    }

    @Test
    void generatesIndependentIdPerCall() {
        RequestTemplate firstTemplate = new RequestTemplate().uri("/inner/workflow/v1/approvals/start");
        RequestTemplate secondTemplate = new RequestTemplate().uri("/inner/workflow/v1/approvals/start");

        interceptor.apply(firstTemplate);
        interceptor.apply(secondTemplate);

        assertNotEquals(single(firstTemplate, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER),
                single(secondTemplate, HttpHeaderConstants.FEIGN_REQUEST_ID_HEADER));
    }

    private String single(RequestTemplate template, String name) {
        Collection<String> values = template.headers().get(name);
        return values == null || values.isEmpty() ? null : values.iterator().next();
    }
}

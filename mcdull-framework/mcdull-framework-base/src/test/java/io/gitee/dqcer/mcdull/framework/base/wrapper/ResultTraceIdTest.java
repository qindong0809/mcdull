package io.gitee.dqcer.mcdull.framework.base.wrapper;

import io.gitee.dqcer.mcdull.framework.base.constants.HttpHeaderConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Result.getTraceId() 的读取源回归。
 *
 * <p>traceId 的权威源是 MDC（HttpTraceLogFilter 写入，MdcContextPropagator 跨线程传播）。
 * Result 不再依赖会话对象，因此 base 可以独立于 storage 模块存在。
 */
class ResultTraceIdTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("MDC 有 traceId 时返回该值")
    void shouldReturnTraceIdFromMdc() {
        MDC.put(HttpHeaderConstants.LOG_TRACE_ID, "trace-123");
        Result<String> result = Result.success("ok");

        assertEquals("trace-123", result.getTraceId());
    }

    @Test
    @DisplayName("MDC 无 traceId 时返回空串，不抛异常")
    void shouldReturnEmptyWhenMdcHasNoTraceId() {
        Result<String> result = Result.success("ok");

        assertEquals("", result.getTraceId());
    }
}

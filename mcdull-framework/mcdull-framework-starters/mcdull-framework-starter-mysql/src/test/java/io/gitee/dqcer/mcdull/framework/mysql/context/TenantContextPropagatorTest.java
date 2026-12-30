package io.gitee.dqcer.mcdull.framework.mysql.context;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 租户上下文跨线程传播契约测试。
 */
class TenantContextPropagatorTest {

    private final TenantContextPropagator propagator = new TenantContextPropagator();

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("未绑定时捕获为 null")
    void shouldCaptureNullWhenUnbound() {
        assertNull(propagator.capture());
    }

    @Test
    @DisplayName("捕获不可变快照并在执行线程回放")
    void shouldCaptureAndApplySnapshot() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
        Object snapshot = propagator.capture();

        TenantContext.clear();
        assertNull(TenantContext.current());

        propagator.apply(snapshot);
        assertEquals("42", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.ROW, TenantContext.currentMode());
        assertEquals(snapshot, TenantContext.current());
    }

    @Test
    @DisplayName("apply(null) 显式清空执行线程残留上下文")
    void shouldClearOnNullSnapshot() {
        TenantContext.bind("1", TenantIsolationMode.DATABASE);
        propagator.apply(null);
        assertNull(TenantContext.current());
    }
}

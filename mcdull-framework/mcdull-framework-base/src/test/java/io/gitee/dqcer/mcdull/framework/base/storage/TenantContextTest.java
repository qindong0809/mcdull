package io.gitee.dqcer.mcdull.framework.base.storage;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 租户上下文 fail-closed 契约守护。
 */
class TenantContextTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("未绑定上下文时读取租户ID与模式一律 fail-closed")
    void shouldFailClosedWhenUnbound() {
        assertNull(TenantContext.current());
        assertRoutingViolation(TenantContext::currentTenantId);
        assertRoutingViolation(TenantContext::currentMode);
    }

    @Test
    @DisplayName("绑定后可读出唯一事实源，clear 后重新 fail-closed")
    void shouldBindAndClear() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
        assertEquals("42", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.ROW, TenantContext.currentMode());
        assertEquals(new TenantContext.Snapshot("42", TenantIsolationMode.ROW), TenantContext.current());

        TenantContext.clear();
        assertRoutingViolation(TenantContext::currentTenantId);
    }

    @Test
    @DisplayName("非法绑定参数 fail-closed")
    void shouldRejectInvalidBind() {
        assertRoutingViolation(() -> TenantContext.bind("", TenantIsolationMode.ROW));
        assertRoutingViolation(() -> TenantContext.bind(null, TenantIsolationMode.ROW));
        assertRoutingViolation(() -> TenantContext.bind("42", null));
    }

    @Test
    @DisplayName("withTenant 执行后恢复外层上下文，异常时同样恢复")
    void shouldRestoreContextAfterWithTenant() {
        TenantContext.bind("1", TenantIsolationMode.DATABASE);
        TenantContext.withTenant("2", TenantIsolationMode.ROW, () ->
                assertEquals("2", TenantContext.currentTenantId()));
        assertEquals("1", TenantContext.currentTenantId());
        assertEquals(TenantIsolationMode.DATABASE, TenantContext.currentMode());

        assertThrows(IllegalStateException.class, () -> TenantContext.withTenant("3", TenantIsolationMode.ROW, () -> {
            assertEquals("3", TenantContext.currentTenantId());
            throw new IllegalStateException("boom");
        }));
        assertEquals("1", TenantContext.currentTenantId());
    }

    @Test
    @DisplayName("withTenant 从无上下文进入后清理干净")
    void shouldClearContextAfterWithTenantFromUnbound() {
        TenantContext.withTenant("9", TenantIsolationMode.ROW, () ->
                assertEquals("9", TenantContext.currentTenantId()));
        assertNull(TenantContext.current());
    }

    @Test
    @DisplayName("子线程继承不可变快照")
    void shouldInheritSnapshotToChildThread() throws InterruptedException {
        TenantContext.bind("7", TenantIsolationMode.ROW);
        AtomicReference<String> observed = new AtomicReference<>();
        Thread child = new Thread(() -> observed.set(TenantContext.currentTenantId()));
        child.start();
        child.join();
        assertEquals("7", observed.get());
    }

    @Test
    @DisplayName("隔离模式按 code 解析，未知 code fail-closed")
    void shouldParseIsolationMode() {
        assertEquals(TenantIsolationMode.DATABASE, TenantIsolationMode.ofCode(1));
        assertEquals(TenantIsolationMode.ROW, TenantIsolationMode.ofCode(2));
        assertRoutingViolation(() -> TenantIsolationMode.ofCode(99));
        assertRoutingViolation(() -> TenantIsolationMode.ofCode(null));
    }

    private static void assertRoutingViolation(Runnable action) {
        TenantRoutingException ex = assertThrows(TenantRoutingException.class, action::run);
        assertEquals(TenantCode.ROUTING_VIOLATION.getMessage(), ex.getMessageCode());
    }
}

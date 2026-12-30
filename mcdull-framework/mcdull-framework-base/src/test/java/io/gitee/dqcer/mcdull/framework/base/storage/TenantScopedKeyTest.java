package io.gitee.dqcer.mcdull.framework.base.storage;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 租户级缓存 key 构造契约：与 TenantContext 同源、fail-closed。
 */
class TenantScopedKeyTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    @DisplayName("无上下文时拒绝构造租户级 key")
    void shouldFailClosedWhenUnbound() {
        TenantRoutingException ex = assertThrows(TenantRoutingException.class,
                () -> TenantScopedKey.scoped("detail:1"));
        assertEquals(TenantCode.ROUTING_VIOLATION.getMessage(), ex.getMessageCode());
    }

    @Test
    @DisplayName("按当前租户生成隔离的 key")
    void shouldScopeKeyByTenant() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
        assertEquals("t:42:detail:1", TenantScopedKey.scoped("detail:1"));

        TenantContext.bind("99", TenantIsolationMode.ROW);
        assertEquals("t:99:detail:1", TenantScopedKey.scoped("detail:1"));
    }

    @Test
    @DisplayName("空业务 key 拒绝构造")
    void shouldRejectBlankKey() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
        assertThrows(IllegalArgumentException.class, () -> TenantScopedKey.scoped(""));
        assertThrows(IllegalArgumentException.class, () -> TenantScopedKey.scoped(null));
    }
}

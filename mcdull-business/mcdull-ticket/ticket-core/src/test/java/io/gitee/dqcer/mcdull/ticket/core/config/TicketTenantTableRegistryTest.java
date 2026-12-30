package io.gitee.dqcer.mcdull.ticket.core.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工单模块租户表注册表契约测试。
 */
class TicketTenantTableRegistryTest {

    private final TicketTenantTableRegistry registry = new TicketTenantTableRegistry();

    @Test
    @DisplayName("tk_ 前缀表受管，大小写不敏感")
    void shouldMatchTicketTables() {
        assertTrue(registry.isTenantTable("tk_ticket"));
        assertTrue(registry.isTenantTable("TK_TICKET_APPROVAL_REF"));
    }

    @Test
    @DisplayName("平台表与未知表不受管")
    void shouldIgnoreNonTicketTables() {
        assertFalse(registry.isTenantTable("sys_user"));
        assertFalse(registry.isTenantTable("flow_instance"));
        assertFalse(registry.isTenantTable(null));
    }
}

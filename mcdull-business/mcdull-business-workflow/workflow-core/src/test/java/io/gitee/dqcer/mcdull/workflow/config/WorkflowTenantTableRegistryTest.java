package io.gitee.dqcer.mcdull.workflow.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工作流模块租户表注册表契约测试。
 */
class WorkflowTenantTableRegistryTest {

    private final WorkflowTenantTableRegistry registry = new WorkflowTenantTableRegistry();

    @Test
    @DisplayName("补齐 workflow_idempotency，大小写不敏感")
    void shouldCoverWorkflowIdempotency() {
        assertTrue(registry.isTenantTable("workflow_idempotency"));
        assertTrue(registry.isTenantTable("WORKFLOW_IDEMPOTENCY"));
    }

    @Test
    @DisplayName("其余表交由默认注册表或业务注册表判定")
    void shouldIgnoreOtherTables() {
        assertFalse(registry.isTenantTable("flow_instance"));
        assertFalse(registry.isTenantTable("tk_ticket"));
        assertFalse(registry.isTenantTable(null));
    }
}

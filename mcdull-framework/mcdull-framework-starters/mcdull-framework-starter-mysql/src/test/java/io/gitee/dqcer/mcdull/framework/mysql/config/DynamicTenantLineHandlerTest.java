package io.gitee.dqcer.mcdull.framework.mysql.config;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTableRegistry;
import net.sf.jsqlparser.expression.StringValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 动态租户行级处理器契约测试：覆盖现网 flow_* 回归、SPI 扩展与 fail-closed。
 */
class DynamicTenantLineHandlerTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private DynamicTenantLineHandler handler() {
        return new DynamicTenantLineHandler(List.of(
                new DefaultTenantTableRegistry(),
                tableName -> tableName.startsWith("tk_")));
    }

    @Test
    @DisplayName("租户值取 TenantContext 并以 StringValue 对齐 varchar(40)")
    void shouldUseStringValueFromTenantContext() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
        assertEquals(new StringValue("42"), handler().getTenantId());
        assertEquals("tenant_id", handler().getTenantIdColumn());
    }

    @Test
    @DisplayName("无租户上下文时 fail-closed，禁止回退到 0")
    void shouldFailClosedWhenContextMissing() {
        TenantRoutingException ex = assertThrows(TenantRoutingException.class, () -> handler().getTenantId());
        assertEquals(TenantCode.ROUTING_VIOLATION.getMessage(), ex.getMessageCode());
    }

    @Test
    @DisplayName("现网 8 张 flow_* 表与 spi 扩展表均受管，未知表忽略")
    void shouldIgnoreTablesByRegistryUnion() {
        DynamicTenantLineHandler handler = handler();
        assertFalse(handler.ignoreTable("flow_instance"), "现网 flow_* 表必须继续受管");
        assertFalse(handler.ignoreTable("FLOW_EVENT_OUTBOX"), "表名大小写不敏感");
        assertFalse(handler.ignoreTable("tk_ticket"), "业务模块通过 SPI 扩展的表必须受管");
        assertTrue(handler.ignoreTable("sys_user"), "平台表不应被注入");
        assertTrue(handler.ignoreTable(null));
    }

    @Test
    @DisplayName("默认注册表仅覆盖 8 张 flow_* 表")
    void shouldDefaultRegistryCoverOnlyFlowTables() {
        TenantTableRegistry registry = new DefaultTenantTableRegistry();
        assertTrue(registry.isTenantTable("flow_definition"));
        assertTrue(registry.isTenantTable("flow_event_outbox"));
        assertFalse(registry.isTenantTable("tk_ticket"));
        assertFalse(registry.isTenantTable("sys_biz_audit"));
    }
}

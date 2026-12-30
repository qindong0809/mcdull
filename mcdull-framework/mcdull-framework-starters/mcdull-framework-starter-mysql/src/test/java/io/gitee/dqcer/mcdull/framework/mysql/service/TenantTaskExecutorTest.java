package io.gitee.dqcer.mcdull.framework.mysql.service;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.properties.DataSourceProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantRoutingDecision;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 后台任务租户上下文绑定测试。
 */
class TenantTaskExecutorTest {

    private SwitchableDataSource switchableDataSource;
    private TenantTaskExecutor executor;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        switchableDataSource = mock(SwitchableDataSource.class);
        when(switchableDataSource.containsDataSource("tenant_42")).thenReturn(true);

        TenantRoutingDecision.DataSource ds = new TenantRoutingDecision.DataSource(
                "tenant_42", 42, "jdbc:mysql://localhost:3306/tenant_42", "root", "pwd");
        TenantDataSourceResolver resolver = new TenantDataSourceResolver() {
            @Override
            public TenantRoutingDecision resolveRouting(String userId, Integer tenantId, Boolean administratorFlag) {
                throw new UnsupportedOperationException();
            }

            @Override
            public Map<Integer, TenantRoutingDecision> resolveForTasks(String applicationCode) {
                return Map.of(42, new TenantRoutingDecision(true, ds, TenantRoutingDecision.ISOLATION_ROW));
            }
        };
        ObjectProvider<TenantDataSourceResolver> provider = mock(ObjectProvider.class);
        when(provider.orderedStream()).thenAnswer(inv -> Stream.of(resolver));

        executor = new TenantTaskExecutor(provider, switchableDataSource, new DataSourceProperties());
        DynamicContextHolder.clear();
        TenantContext.clear();
    }

    @AfterEach
    void tearDown() {
        DynamicContextHolder.clear();
        TenantContext.clear();
    }

    @Test
    @DisplayName("后台任务 action 执行期间绑定租户上下文，结束后恢复")
    void shouldBindTenantContextDuringTask() {
        AtomicReference<String> observed = new AtomicReference<>();
        AtomicReference<TenantIsolationMode> mode = new AtomicReference<>();

        executor.execute("workflow", tenantId -> {
            observed.set(TenantContext.currentTenantId());
            mode.set(TenantContext.currentMode());
        });

        assertEquals("42", observed.get());
        assertEquals(TenantIsolationMode.ROW, mode.get());
        assertNull(TenantContext.current(), "任务结束后必须恢复上下文，避免污染后续任务");
        assertNull(DynamicContextHolder.peek(), "任务结束后数据源栈必须出栈");
    }
}

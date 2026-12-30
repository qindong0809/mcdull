package io.gitee.dqcer.mcdull.workflow.core.application;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.gitee.dqcer.mcdull.workflow.model.entity.WorkflowIdempotencyEntity;
import io.gitee.dqcer.mcdull.workflow.web.mapper.WorkflowIdempotencyMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 幂等组件租户上下文 fail-closed 契约测试。
 */
class WorkflowIdempotencyExecutorTest {

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private WorkflowIdempotencyExecutor executor(WorkflowIdempotencyMapper mapper) {
        WorkflowIdempotencyExecutor executor = new WorkflowIdempotencyExecutor();
        ReflectionTestUtils.setField(executor, "idempotencyMapper", mapper);
        ReflectionTestUtils.setField(executor, "objectMapper", new ObjectMapper());
        return executor;
    }

    @Test
    @DisplayName("无租户上下文时幂等写入 fail-closed，禁止回退 0")
    void shouldFailClosedWithoutTenantContext() {
        WorkflowIdempotencyMapper mapper = mock(WorkflowIdempotencyMapper.class);
        TenantRoutingException ex = assertThrows(TenantRoutingException.class,
                () -> executor(mapper).execute(dto -> "ok", "payload", "req-1", String.class));
        assertEquals(TenantCode.ROUTING_VIOLATION.getMessage(), ex.getMessageCode());
    }

    @Test
    @DisplayName("有租户上下文时幂等记录携带该租户归属")
    void shouldBindTenantFromContext() {
        WorkflowIdempotencyMapper mapper = mock(WorkflowIdempotencyMapper.class);
        AtomicReference<WorkflowIdempotencyEntity> captured = new AtomicReference<>();
        when(mapper.insert(any(WorkflowIdempotencyEntity.class))).thenAnswer(inv -> {
            captured.set(inv.getArgument(0));
            return 1;
        });

        TenantContext.bind("42", TenantIsolationMode.ROW);
        String result = executor(mapper).execute(dto -> "ok", "payload", "req-1", String.class);

        assertEquals("ok", result);
        assertEquals("42", captured.get().getTenantId());
    }
}

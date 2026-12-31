package io.gitee.dqcer.mcdull.ticket.core.web.service.impl;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketApprovalRefEntity;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketApprovalRefMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketIdempotencyMapper;
import io.gitee.dqcer.mcdull.ticket.core.web.mapper.TicketMapper;
import io.gitee.dqcer.mcdull.workflow.api.model.dto.WorkflowEventDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 回调租户一致性守护：上下文租户与关联记录归属不一致时必须拒绝，杜绝跨租户误投递。
 */
@ExtendWith(MockitoExtension.class)
class TicketApprovalCallbackServiceImplTest {

    @Mock
    private TicketApprovalRefMapper approvalRefMapper;
    @Mock
    private TicketIdempotencyMapper idempotencyMapper;
    @Mock
    private TicketMapper ticketMapper;

    @InjectMocks
    private TicketApprovalCallbackServiceImpl service;

    @BeforeEach
    void setUp() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldRejectWhenRefTenantMismatch() {
        WorkflowEventDTO dto = new WorkflowEventDTO();
        dto.setEventType("PROCESS_COMPLETED");
        dto.setAggregateId("flow-1");
        TicketApprovalRefEntity ref = new TicketApprovalRefEntity();
        ref.setTenantId("99");
        when(approvalRefMapper.selectByFlowInstanceId("flow-1")).thenReturn(ref);

        assertTrue(service.onWorkflowEvent(dto));

        verify(idempotencyMapper, never()).insert(any(io.gitee.dqcer.mcdull.ticket.core.model.entity.TicketIdempotencyEntity.class));
        verify(ticketMapper, never()).selectOne(any());
    }

    @Test
    void shouldFailClosedWithoutTenantContext() {
        TenantContext.clear();
        WorkflowEventDTO dto = new WorkflowEventDTO();
        dto.setEventType("PROCESS_COMPLETED");
        dto.setAggregateId("flow-1");

        org.junit.jupiter.api.Assertions.assertThrows(
                io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException.class,
                () -> service.onWorkflowEvent(dto));
        verify(approvalRefMapper, never()).selectByFlowInstanceId(any());
    }
}

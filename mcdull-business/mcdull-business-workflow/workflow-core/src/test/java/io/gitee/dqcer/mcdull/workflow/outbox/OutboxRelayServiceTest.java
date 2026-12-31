package io.gitee.dqcer.mcdull.workflow.outbox;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantIsolationMode;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTaskExecutorPort;
import io.gitee.dqcer.mcdull.workflow.api.constants.WorkflowConstant;
import io.gitee.dqcer.mcdull.workflow.core.application.EventDeliveryPort;
import io.gitee.dqcer.mcdull.workflow.core.application.OutboxRelayService;
import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.web.manager.OutboxManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxRelayServiceTest {

    @Mock
    private TenantTaskExecutorPort tenantTaskExecutor;
    @Mock
    private OutboxManager outboxManager;
    @Mock
    private EventDeliveryPort eventDeliveryPort;
    @InjectMocks
    private OutboxRelayService service;

    @BeforeEach
    void setUp() {
        TenantContext.bind("42", TenantIsolationMode.ROW);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldMoveEventToDeadLetterWithoutSchedulingRetryWhenExhausted() {
        Date lockedAt = new Date();
        stubTenantExecution();
        when(outboxManager.claim(any(Date.class), anyInt())).thenReturn(List.of(event(7, lockedAt)));
        when(eventDeliveryPort.deliver(anyString(), anyString(), anyString(), anyString(), anyString())).thenReturn(false);

        service.runOnce();

        verify(eventDeliveryPort).deliver(eq("42"), anyString(), anyString(), anyString(), anyString());
        verify(outboxManager).markRetry(eq(1L), eq(8), isNull(), eq(true), eq(lockedAt));
    }

    @Test
    void shouldScheduleBackoffWhenRetriesNotExhausted() {
        Date lockedAt = new Date();
        stubTenantExecution();
        when(outboxManager.claim(any(Date.class), anyInt())).thenReturn(List.of(event(2, lockedAt)));
        when(eventDeliveryPort.deliver(anyString(), anyString(), anyString(), anyString(), anyString())).thenReturn(false);

        service.runOnce();

        ArgumentCaptor<Date> retryAtCaptor = ArgumentCaptor.forClass(Date.class);
        verify(outboxManager).markRetry(eq(1L), eq(3), retryAtCaptor.capture(), eq(false), eq(lockedAt));
        assertThat(retryAtCaptor.getValue()).isNotNull().isAfter(new Date());
    }

    @Test
    void shouldMarkSentWithLeaseCredentialOnSuccessfulDelivery() {
        Date lockedAt = new Date();
        stubTenantExecution();
        when(outboxManager.claim(any(Date.class), anyInt())).thenReturn(List.of(event(0, lockedAt)));
        when(eventDeliveryPort.deliver(anyString(), anyString(), anyString(), anyString(), anyString())).thenReturn(true);

        service.runOnce();

        verify(outboxManager).markSent(1L, lockedAt);
        verify(outboxManager, never()).markRetry(anyLong(), anyInt(), any(), eq(true), any());
    }

    private void stubTenantExecution() {
        doAnswer(invocation -> {
            IntConsumer action = invocation.getArgument(1);
            action.accept(1);
            return null;
        }).when(tenantTaskExecutor).execute(eq(WorkflowConstant.APPLICATION_CODE), any(IntConsumer.class));
    }

    private OutboxEventBO event(int retryCount, Date lockedAt) {
        OutboxEventBO event = new OutboxEventBO();
        event.setId(1L);
        event.setEventType("PROCESS_STARTED");
        event.setFlowCode("demo-flow");
        event.setAggregateId("1001");
        event.setPayloadJson("{}");
        event.setRetryCount(retryCount);
        event.setLockedAt(lockedAt);
        return event;
    }
}

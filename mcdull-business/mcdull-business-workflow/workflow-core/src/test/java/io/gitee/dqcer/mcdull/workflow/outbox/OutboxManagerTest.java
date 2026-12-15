package io.gitee.dqcer.mcdull.workflow.outbox;

import io.gitee.dqcer.mcdull.workflow.model.bo.OutboxEventBO;
import io.gitee.dqcer.mcdull.workflow.model.enums.OutboxStatusEnum;
import io.gitee.dqcer.mcdull.workflow.web.manager.OutboxManager;
import io.gitee.dqcer.mcdull.workflow.web.mapper.OutboxMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxManagerTest {

    @Mock
    private OutboxMapper outboxMapper;

    @InjectMocks
    private OutboxManager outboxManager;

    @Test
    void claimShouldBindLeaseAndBackfillCredential() {
        Date now = new Date();
        OutboxEventBO event = new OutboxEventBO();
        event.setId(1L);
        when(outboxMapper.lockPending(eq(now), eq(100), eq(OutboxStatusEnum.claimableCodes())))
                .thenReturn(List.of(event));

        List<OutboxEventBO> claimed = outboxManager.claim(now, 100);

        assertThat(claimed).hasSize(1);

        ArgumentCaptor<Date> leaseCaptor = ArgumentCaptor.forClass(Date.class);
        verify(outboxMapper).markProcessing(eq(List.of(1L)), leaseCaptor.capture(), eq(now),
                eq(OutboxStatusEnum.processingCode()), eq(OutboxStatusEnum.claimableCodes()));
        // 真正要守护的是：回填给 BO 的凭证与写入数据库的凭证完全一致。
        // 不在这里断言租约时长常量，避免测试与实现配置耦合。
        assertThat(claimed.get(0).getLockedAt()).isEqualTo(leaseCaptor.getValue()).isAfter(now);
    }

    @Test
    void claimShouldReturnEmptyWithoutMarkProcessing() {
        Date now = new Date();
        when(outboxMapper.lockPending(eq(now), eq(100), eq(OutboxStatusEnum.claimableCodes())))
                .thenReturn(Collections.emptyList());

        assertThat(outboxManager.claim(now, 100)).isEmpty();
        verify(outboxMapper, never()).markProcessing(anyList(), any(), any(), anyString(), anyList());
    }

    @Test
    void markRetryShouldWriteDeadStatusWhenTerminal() {
        Date lockedAt = new Date();

        outboxManager.markRetry(1L, 8, null, true, lockedAt);

        verify(outboxMapper).markRetry(1L, 8, null, OutboxStatusEnum.DEAD.getCode(),
                OutboxStatusEnum.PROCESSING.getCode(), lockedAt);
    }

    @Test
    void markRetryShouldWritePendingStatusWhenNotTerminal() {
        Date lockedAt = new Date();
        Date retryAt = new Date();

        outboxManager.markRetry(1L, 3, retryAt, false, lockedAt);

        verify(outboxMapper).markRetry(1L, 3, retryAt, OutboxStatusEnum.PENDING.getCode(),
                OutboxStatusEnum.PROCESSING.getCode(), lockedAt);
    }

    @Test
    void markSentShouldPassLeaseCredential() {
        Date lockedAt = new Date();

        outboxManager.markSent(1L, lockedAt);

        verify(outboxMapper).markSent(1L, OutboxStatusEnum.SENT.getCode(),
                OutboxStatusEnum.PROCESSING.getCode(), lockedAt);
    }
}

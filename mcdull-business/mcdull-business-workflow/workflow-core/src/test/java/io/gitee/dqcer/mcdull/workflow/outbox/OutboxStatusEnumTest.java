package io.gitee.dqcer.mcdull.workflow.outbox;

import io.gitee.dqcer.mcdull.workflow.model.enums.OutboxStatusEnum;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 状态机不变量守护：防止"终态仍可被领取/排期"的语义漂移复发。
 */
class OutboxStatusEnumTest {

    @Test
    void claimableCodesShouldOnlyContainPending() {
        assertThat(OutboxStatusEnum.claimableCodes())
                .containsExactly(OutboxStatusEnum.PENDING.getCode());
    }

    @Test
    void deadLetterStatusMustNotBeClaimable() {
        assertThat(OutboxStatusEnum.claimableCodes())
                .doesNotContain(OutboxStatusEnum.DEAD.getCode(), OutboxStatusEnum.SENT.getCode());
    }

    @Test
    void terminalFailureAndRetryWaitingMustBeMutuallyExclusive() {
        assertThat(OutboxStatusEnum.terminalFailureCode())
                .isEqualTo(OutboxStatusEnum.DEAD.getCode())
                .isNotEqualTo(OutboxStatusEnum.retryWaitingCode());
    }
}

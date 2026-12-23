package io.gitee.dqcer.mcdull.ticket.core.domain;

import io.gitee.dqcer.mcdull.ticket.api.enums.SlaStatusEnum;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * SLA 自然时间计算测试（V2.2 第 9 节：不依赖工作日历）。
 */
class TicketSlaCalculatorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 23, 10, 0);

    @Test
    void deadlinesUseNaturalTime() {
        assertEquals(NOW.plusMinutes(30), TicketSlaCalculator.responseDeadline(NOW, 30));
        assertEquals(NOW.plusHours(8), TicketSlaCalculator.resolveDeadline(NOW, 480));
    }

    @Test
    void statusProgression() {
        LocalDateTime responseDeadline = NOW.plusMinutes(30);
        LocalDateTime resolveDeadline = NOW.plusHours(8);
        assertEquals(SlaStatusEnum.NORMAL,
                TicketSlaCalculator.status(false, NOW, responseDeadline, resolveDeadline, null, null, 10));
        assertEquals(SlaStatusEnum.WARNING,
                TicketSlaCalculator.status(false, NOW.plusMinutes(25), responseDeadline, resolveDeadline, null, null, 10));
        assertEquals(SlaStatusEnum.BREACHED,
                TicketSlaCalculator.status(false, NOW.plusMinutes(31), responseDeadline, resolveDeadline, null, null, 10));
        assertEquals(SlaStatusEnum.PAUSED,
                TicketSlaCalculator.status(true, NOW.plusHours(2), responseDeadline, resolveDeadline, null, null, 10));
        assertEquals(SlaStatusEnum.COMPLETED,
                TicketSlaCalculator.status(false, NOW.plusHours(2), responseDeadline, resolveDeadline, NOW.plusMinutes(10), NOW.plusHours(2), 10));
    }

    @Test
    void elapsedMinutesExcludesPause() {
        assertEquals(90L, TicketSlaCalculator.elapsedMinutes(NOW, NOW.plusMinutes(120), 30));
    }
}

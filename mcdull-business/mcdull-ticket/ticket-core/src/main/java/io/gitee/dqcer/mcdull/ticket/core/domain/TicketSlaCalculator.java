package io.gitee.dqcer.mcdull.ticket.core.domain;

import io.gitee.dqcer.mcdull.ticket.api.enums.SlaStatusEnum;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * SLA 自然时间计算（Ticket V2.2 第 9 节，首期 NATURAL）。
 *
 * <p>周末、法定节假日、非工作时间均正常计时；暂停区间从有效耗时中扣除。
 * 工作日历（WORKING）为模型预留扩展，首期不启用。</p>
 */
public final class TicketSlaCalculator {

    private TicketSlaCalculator() {
    }

    public static LocalDateTime responseDeadline(LocalDateTime submittedAt, long responseMinutes) {
        return submittedAt.plusMinutes(responseMinutes);
    }

    public static LocalDateTime resolveDeadline(LocalDateTime submittedAt, long resolutionMinutes) {
        return submittedAt.plusMinutes(resolutionMinutes);
    }

    /**
     * 计算当前 SLA 状态（自然时间）。
     *
     * @param paused         是否处于挂起暂停
     * @param firstResponseAt 首次响应时间，null 表示未响应
     * @param resolvedAt     解决时间，null 表示未解决
     */
    public static SlaStatusEnum status(boolean paused, LocalDateTime now,
                                       LocalDateTime responseDeadline, LocalDateTime resolveDeadline,
                                       LocalDateTime firstResponseAt, LocalDateTime resolvedAt,
                                       long warningMinutes) {
        if (paused) {
            return SlaStatusEnum.PAUSED;
        }
        if (resolvedAt != null) {
            return SlaStatusEnum.COMPLETED;
        }
        LocalDateTime effectiveNow = now == null ? LocalDateTime.now() : now;
        boolean responseBreached = firstResponseAt == null && effectiveNow.isAfter(responseDeadline);
        boolean resolveBreached = effectiveNow.isAfter(resolveDeadline);
        if (responseBreached || resolveBreached) {
            return SlaStatusEnum.BREACHED;
        }
        boolean responseWarning = firstResponseAt == null
                && !effectiveNow.isBefore(responseDeadline.minusMinutes(warningMinutes));
        boolean resolveWarning = !effectiveNow.isBefore(resolveDeadline.minusMinutes(warningMinutes));
        if (responseWarning || resolveWarning) {
            return SlaStatusEnum.WARNING;
        }
        return SlaStatusEnum.NORMAL;
    }

    /**
     * 累计有效耗时（分钟，自然时间）。
     */
    public static long elapsedMinutes(LocalDateTime start, LocalDateTime end, long pausedMinutes) {
        long total = Duration.between(start, end).toMinutes();
        return Math.max(0L, total - Math.max(0L, pausedMinutes));
    }
}

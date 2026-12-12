package io.gitee.dqcer.mcdull.framework.scheduler.operation;

import java.time.Instant;

/**
 * 调度任务状态判定工具。
 * <p>暂停通过把 {@code scheduled_tasks.execution_time} 置为 db-scheduler 的 NEVER 哨兵时间实现：
 * 任务行保留，重启后仍保持暂停，恢复时再按原调度定义计算下一次执行时间。
 *
 * @author dqcer
 * @since 1.0.0
 */
public final class SchedulerStatus {

    /**
     * 与 db-scheduler {@code Schedule.NEVER} 保持一致，暂停任务的 execution_time 会被置为该值。
     */
    public static final Instant PAUSED_UNTIL = Instant.parse("2500-01-01T12:00:00Z");

    /** 任务展示状态：已暂停 */
    public static final String PAUSED = "PAUSED";

    private SchedulerStatus() {
    }

    /**
     * 判断执行时间是否表示"已暂停"。
     */
    public static boolean isPaused(Instant executionTime) {
        return executionTime != null && !executionTime.isBefore(PAUSED_UNTIL);
    }

    /**
     * 按任务快照推导展示状态。
     * <p>优先级：已暂停 > 执行中 > 连续失败 > 成功 > 待执行。
     */
    public static String statusOf(TaskExecutionVO task) {
        if (task == null) {
            return "UNKNOWN";
        }
        if (isPaused(task.getExecutionTime())) {
            return PAUSED;
        }
        if (task.isPicked()) {
            return "RUNNING";
        }
        if (task.getConsecutiveFailures() > 0) {
            return "FAILED";
        }
        if (task.getLastSuccess() != null) {
            return "SUCCESS";
        }
        return "PENDING";
    }
}

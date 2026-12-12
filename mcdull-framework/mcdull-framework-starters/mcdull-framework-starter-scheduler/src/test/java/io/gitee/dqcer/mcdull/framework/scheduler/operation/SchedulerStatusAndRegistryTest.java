package io.gitee.dqcer.mcdull.framework.scheduler.operation;

import com.github.kagkarlsson.scheduler.task.schedule.CronSchedule;
import com.github.kagkarlsson.scheduler.task.schedule.FixedDelay;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 暂停状态判定与调度定义注册表测试。
 *
 * @author dqcer
 * @since 1.0.0
 */
class SchedulerStatusAndRegistryTest {

    @Test
    void pausedTaskIsDetected() {
        assertTrue(SchedulerStatus.isPaused(SchedulerStatus.PAUSED_UNTIL));
        assertFalse(SchedulerStatus.isPaused(Instant.parse("2026-01-01T00:00:00Z")));

        TaskExecutionVO paused = TaskExecutionVO.builder()
                .taskName("backup")
                .executionTime(SchedulerStatus.PAUSED_UNTIL)
                .picked(true)
                .build();
        assertEquals("PAUSED", SchedulerStatus.statusOf(paused));

        TaskExecutionVO running = TaskExecutionVO.builder()
                .taskName("backup")
                .executionTime(Instant.parse("2026-01-01T00:00:00Z"))
                .picked(true)
                .build();
        assertEquals("RUNNING", SchedulerStatus.statusOf(running));
    }

    @Test
    void registryComputesNextExecutionFromSchedule() {
        TaskScheduleRegistry registry = new TaskScheduleRegistry();
        Instant from = Instant.parse("2026-01-01T00:00:00Z");

        registry.register("cron-task", new CronSchedule("0 0 2 * * ?"));
        Instant cronNext = registry.nextExecutionTime("cron-task", from);
        assertTrue(cronNext.isAfter(from));

        registry.register("delay-task", FixedDelay.ofMillis(10_000));
        Instant delayNext = registry.nextExecutionTime("delay-task", from);
        assertEquals(from.plusSeconds(10), delayNext);
    }
}

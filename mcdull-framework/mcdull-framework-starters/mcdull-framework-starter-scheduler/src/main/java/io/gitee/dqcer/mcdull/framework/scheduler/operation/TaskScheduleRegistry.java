package io.gitee.dqcer.mcdull.framework.scheduler.operation;

import com.github.kagkarlsson.scheduler.task.ExecutionComplete;
import com.github.kagkarlsson.scheduler.task.schedule.Schedule;
import io.gitee.dqcer.mcdull.framework.scheduler.exception.SchedulerException;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 任务调度定义注册表。
 * <p>在任务转换/注册阶段记录每个任务的原始 Schedule，供管理端"恢复任务"时计算下一次执行时间。
 * <p>注册表是内存态，随应用启动自动重建；不新增数据库表。
 *
 * @author dqcer
 * @since 1.0.0
 */
@Slf4j
public class TaskScheduleRegistry {

    private final Map<String, Schedule> schedules = new ConcurrentHashMap<>();

    /**
     * 注册调度定义。重复注册以最后一次为准。
     */
    public void register(String taskName, Schedule schedule) {
        if (taskName == null || schedule == null) {
            return;
        }
        schedules.put(taskName, schedule);
    }

    /**
     * 从给定时刻起计算下一次执行时间。
     * <p>CronSchedule 返回下一个 cron 时点；FixedDelay 返回 from + delay。
     *
     * @param taskName 任务名称
     * @param from     计算基准时间
     * @return 下一次执行时间
     */
    public Instant nextExecutionTime(String taskName, Instant from) {
        Schedule schedule = schedules.get(taskName);
        if (schedule == null) {
            throw new SchedulerException("任务调度定义不存在: " + taskName);
        }
        // 不能用 getInitialExecutionTime：FixedDelay 的该方法直接返回入参，会导致恢复后立即执行。
        // simulatedSuccess(from) 下 CronSchedule 返回下一个 cron 时点，FixedDelay 返回 from + delay。
        Instant next = schedule.getNextExecutionTime(ExecutionComplete.simulatedSuccess(from));
        if (next == null || Schedule.NEVER.equals(next)) {
            throw new SchedulerException("无法计算任务下一次执行时间: " + taskName);
        }
        return next;
    }

    /**
     * 是否包含指定任务的调度定义。
     */
    public boolean contains(String taskName) {
        return schedules.containsKey(taskName);
    }
}

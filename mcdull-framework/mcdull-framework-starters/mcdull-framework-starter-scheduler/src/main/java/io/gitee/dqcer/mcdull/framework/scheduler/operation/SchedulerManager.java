package io.gitee.dqcer.mcdull.framework.scheduler.operation;

import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.TaskInstanceId;
import io.gitee.dqcer.mcdull.framework.scheduler.exception.SchedulerException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;

/**
 * 调度器管理门面。
 * <p>封装 db-scheduler 的 Scheduler 和 SchedulerClient，提供 trigger / pause / resume / cancel 等管理能力。
 * <p>单任务暂停通过将 execution_time 置为 NEVER 哨兵时间实现：任务行保留，重启后仍保持暂停；
 * 恢复时按注册表中的原始调度定义计算下一次执行时间，不会立即执行。
 *
 * @author dqcer
 * @since 1.0.0
 */
@Slf4j
public class SchedulerManager {

    /** RecurringTask 的默认实例 ID */
    private static final String DEFAULT_INSTANCE_ID = "RECURRING";

    private final ObjectProvider<Scheduler> schedulerProvider;
    private final ObjectProvider<SchedulerClient> schedulerClientProvider;
    private final TaskScheduleRegistry scheduleRegistry;
    private final TaskQueryService taskQueryService;

    public SchedulerManager(ObjectProvider<Scheduler> schedulerProvider,
                            ObjectProvider<SchedulerClient> schedulerClientProvider,
                            TaskScheduleRegistry scheduleRegistry,
                            TaskQueryService taskQueryService) {
        this.schedulerProvider = schedulerProvider;
        this.schedulerClientProvider = schedulerClientProvider;
        this.scheduleRegistry = scheduleRegistry;
        this.taskQueryService = taskQueryService;
    }

    /**
     * 手动触发一次任务（立即执行，不管 cron 表达式）。已暂停的任务需先恢复。
     *
     * @param taskName 任务名称
     */
    public void trigger(String taskName) {
        TaskExecutionVO task = requireTask(taskName);
        if (SchedulerStatus.isPaused(task.getExecutionTime())) {
            throw new SchedulerException("任务已暂停，请先恢复: " + taskName);
        }
        log.info("[mcdull-scheduler] 手动触发任务: {}", taskName);
        reschedule(taskName, Instant.now());
    }

    /**
     * 取消任务（下次不会再调度，直到重新触发）。
     * <p>注意：周期性任务在应用重启时会被重新注册，本操作不会持久禁用任务；
     * 持久暂停请使用 {@link #pauseTask(String)}。
     *
     * @param taskName 任务名称
     */
    public void cancel(String taskName) {
        log.info("[mcdull-scheduler] 取消任务: {}", taskName);
        try {
            schedulerClient().cancel(TaskInstanceId.of(taskName, DEFAULT_INSTANCE_ID));
        } catch (Exception e) {
            log.error("[mcdull-scheduler] 取消任务失败: {}", taskName, e);
            throw new SchedulerException("取消任务失败: " + taskName, e);
        }
    }

    /**
     * 暂停整个调度器。
     */
    public void pause() {
        log.info("[mcdull-scheduler] 暂停整个调度器");
        scheduler().pause();
    }

    /**
     * 恢复调度器。
     */
    public void resume() {
        log.info("[mcdull-scheduler] 恢复调度器");
        scheduler().resume();
    }

    /**
     * 暂停单个任务：保留调度行，把下次执行时间置为 NEVER。
     * <p>执行中的任务不允许暂停——当前执行完成后 db-scheduler 会按原调度定义重算执行时间，
     * 覆盖哨兵值，导致暂停失效。
     *
     * @param taskName 任务名称
     */
    public void pauseTask(String taskName) {
        TaskExecutionVO task = requireTask(taskName);
        if (task.isPicked()) {
            throw new SchedulerException("任务执行中，不能暂停: " + taskName);
        }
        if (SchedulerStatus.isPaused(task.getExecutionTime())) {
            log.info("[mcdull-scheduler] 任务已处于暂停状态: {}", taskName);
            return;
        }
        log.info("[mcdull-scheduler] 暂停任务: {}", taskName);
        reschedule(taskName, SchedulerStatus.PAUSED_UNTIL);
    }

    /**
     * 恢复已暂停的任务：按原调度定义计算下一次执行时间，不会立即执行。
     *
     * @param taskName 任务名称
     */
    public void resumeTask(String taskName) {
        TaskExecutionVO task = requireTask(taskName);
        if (!SchedulerStatus.isPaused(task.getExecutionTime())) {
            throw new SchedulerException("任务未处于暂停状态: " + taskName);
        }
        Instant next = scheduleRegistry.nextExecutionTime(taskName, Instant.now());
        log.info("[mcdull-scheduler] 恢复任务: {}，下次执行时间: {}", taskName, next);
        reschedule(taskName, next);
    }

    /**
     * 查询指定任务在调度表中的快照。
     */
    public TaskExecutionVO findTask(String taskName) {
        return taskQueryService.listTasks().stream()
                .filter(task -> taskName.equals(task.getTaskName()))
                .findFirst()
                .orElse(null);
    }

    private TaskExecutionVO requireTask(String taskName) {
        TaskExecutionVO task = findTask(taskName);
        if (task == null) {
            throw new SchedulerException("任务不存在: " + taskName);
        }
        return task;
    }

    private void reschedule(String taskName, Instant executionTime) {
        try {
            schedulerClient().reschedule(TaskInstanceId.of(taskName, DEFAULT_INSTANCE_ID), executionTime);
        } catch (Exception e) {
            log.error("[mcdull-scheduler] 调整任务执行时间失败: {}", taskName, e);
            throw new SchedulerException("操作任务失败: " + taskName, e);
        }
    }

    /**
     * 获取底层 Scheduler 实例（高级场景使用）。
     */
    public Scheduler scheduler() {
        return schedulerProvider.getObject();
    }

    /**
     * 获取底层 SchedulerClient 实例（高级场景使用）。
     */
    public SchedulerClient schedulerClient() {
        return schedulerClientProvider.getObject();
    }
}

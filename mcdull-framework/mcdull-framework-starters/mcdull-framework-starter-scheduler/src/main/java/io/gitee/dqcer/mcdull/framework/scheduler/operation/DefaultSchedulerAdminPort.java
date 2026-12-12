package io.gitee.dqcer.mcdull.framework.scheduler.operation;

import lombok.extern.slf4j.Slf4j;

/**
 * 调度管理端口默认实现。
 *
 * @author dqcer
 * @since 1.0.0
 */
@Slf4j
public class DefaultSchedulerAdminPort implements SchedulerAdminPort {

    private final SchedulerManager schedulerManager;
    private final TaskHistoryRepository historyRepository;

    public DefaultSchedulerAdminPort(SchedulerManager schedulerManager,
                                     TaskHistoryRepository historyRepository) {
        this.schedulerManager = schedulerManager;
        this.historyRepository = historyRepository;
    }

    @Override
    public void trigger(String taskName) {
        schedulerManager.trigger(taskName);
    }

    @Override
    public void pause(String taskName) {
        schedulerManager.pauseTask(taskName);
    }

    @Override
    public void resume(String taskName) {
        schedulerManager.resumeTask(taskName);
    }

    @Override
    public int purgeExpiredHistory() {
        if (historyRepository == null) {
            return 0;
        }
        return historyRepository.purgeExpired();
    }

    @Override
    public int markLost(long timeoutMs) {
        if (historyRepository == null) {
            return 0;
        }
        return historyRepository.markLost(timeoutMs);
    }
}

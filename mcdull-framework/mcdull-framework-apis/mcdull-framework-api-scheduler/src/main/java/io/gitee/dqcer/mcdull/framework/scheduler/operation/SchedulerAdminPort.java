package io.gitee.dqcer.mcdull.framework.scheduler.operation;

/**
 * 调度管理端口。
 * <p>契约放在 api 模块，由 starter-scheduler 提供实现，system 模块的管理接口只依赖本端口，
 * 不接触 db-scheduler 原生类型。
 *
 * @author dqcer
 * @since 1.0.0
 */
public interface SchedulerAdminPort {

    /**
     * 立即触发一次任务。已暂停的任务需先恢复。
     */
    void trigger(String taskName);

    /**
     * 暂停任务：保留调度行，将下次执行时间置为 NEVER，重启后仍保持暂停。
     * 执行中的任务不允许暂停。
     */
    void pause(String taskName);

    /**
     * 恢复任务：按原调度定义计算下一次执行时间，不会立即执行。
     */
    void resume(String taskName);

    /**
     * 清理超过保留天数的执行记录，返回删除条数。
     */
    int purgeExpiredHistory();

    /**
     * 把超时未回写的 RUNNING 记录标记为 LOST，返回更新条数。
     *
     * @param timeoutMs 判定超时阈值
     */
    int markLost(long timeoutMs);
}

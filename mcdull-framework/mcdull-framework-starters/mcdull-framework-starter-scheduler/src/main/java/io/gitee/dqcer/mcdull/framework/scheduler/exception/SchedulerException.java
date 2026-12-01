package io.gitee.dqcer.mcdull.framework.scheduler.exception;

/**
 * 定时任务调度异常。
 *
 * <p>starter-scheduler 不依赖 framework-base，因此不复用 BusinessException；
 * 本异常用于把调度框架的受检异常与反射调用异常包装成可识别的类型。
 */
public class SchedulerException extends RuntimeException {

    public SchedulerException(String message) {
        super(message);
    }

    public SchedulerException(String message, Throwable cause) {
        super(message, cause);
    }
}

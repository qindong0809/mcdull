package io.gitee.dqcer.mcdull.framework.mysql.service;

/**
 * 租户任务执行汇总。
 *
 * @author dqcer
 */
public final class TenantTaskResult {

    private final int succeeded;

    private final int failed;

    public TenantTaskResult(int succeeded, int failed) {
        this.succeeded = succeeded;
        this.failed = failed;
    }

    public int getSucceeded() {
        return succeeded;
    }

    public int getFailed() {
        return failed;
    }

    public int getTotal() {
        return succeeded + failed;
    }
}

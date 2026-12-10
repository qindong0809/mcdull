package io.gitee.dqcer.mcdull.framework.spi.datasource;

/**
 * 租户任务执行汇总。
 *
 * <p>作为 {@link TenantTaskExecutorPort} 的返回类型随端口置于 spi，
 * 避免业务 core 为获取结果对象而依赖 starter 实现模块。</p>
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

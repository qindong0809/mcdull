package io.gitee.dqcer.mcdull.framework.spi.datasource;

import java.util.function.IntConsumer;

/**
 * 后台任务切库执行端口。
 *
 * <p>Provider: starter-mysql 的 TenantTaskExecutor；Consumer: 需要遍历租户库执行任务的业务 core。
 * 业务 core 只依赖本端口，不依赖 starter 实现模块，从而保持 core → spi 的依赖方向。</p>
 *
 * @author dqcer
 */
public interface TenantTaskExecutorPort {

    /**
     * 在每个开通该应用的租户库上下文中执行一次 action，单租户失败不影响其余租户。
     *
     * @param applicationCode 调用方应用编码（如 workflow），为空表示不过滤
     * @param action          在租户库上下文中执行的动作，入参为 tenantId
     * @return 成功/失败汇总
     */
    TenantTaskResult execute(String applicationCode, IntConsumer action);
}

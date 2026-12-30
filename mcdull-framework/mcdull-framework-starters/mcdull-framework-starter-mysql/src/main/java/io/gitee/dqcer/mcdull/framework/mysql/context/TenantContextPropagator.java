package io.gitee.dqcer.mcdull.framework.mysql.context;

import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.spi.AsyncContextPropagator;

/**
 * 租户上下文的跨线程传播器。
 *
 * <p>{@link TenantContext.Snapshot} 是不可变 record，捕获即天然防御性拷贝，
 * 提交线程与执行线程不会共享可变容器。异步任务据此继承切库与行级注入所用的同一租户事实源。
 *
 * @author dqcer
 */
public class TenantContextPropagator implements AsyncContextPropagator {

    @Override
    public Object capture() {
        return TenantContext.current();
    }

    @Override
    public void apply(Object snapshot) {
        if (snapshot == null) {
            TenantContext.clear();
            return;
        }
        TenantContext.Snapshot value = (TenantContext.Snapshot) snapshot;
        TenantContext.bind(value.tenantId(), value.mode());
    }
}

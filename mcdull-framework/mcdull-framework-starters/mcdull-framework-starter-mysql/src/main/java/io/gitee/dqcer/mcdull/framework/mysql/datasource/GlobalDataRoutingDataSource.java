package io.gitee.dqcer.mcdull.framework.mysql.datasource;

import io.gitee.dqcer.mcdull.framework.mysql.config.DynamicContextHolder;
import io.gitee.dqcer.mcdull.framework.mysql.config.RoutingDataSource;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingMode;
import io.gitee.dqcer.mcdull.framework.mysql.properties.TenantRoutingProperties;
import io.gitee.dqcer.mcdull.framework.mysql.routing.SwitchableDataSource;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantDataSourceResolver;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jmx.export.annotation.ManagedResource;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

@Component
@ManagedResource(
        objectName = "Customization:name=io.gitee.dqcer.mcdull.framework.mysql.datasource.GlobalDataRoutingDataSource",
        description = "GlobalDataRoutingDataSource")
public class GlobalDataRoutingDataSource extends RoutingDataSource implements SwitchableDataSource {

    @Resource
    private TenantRoutingProperties tenantRoutingProperties;

    @Resource
    private ObjectProvider<TenantDataSourceResolver> resolverProvider;

    @Override
    public void switchDataSource() {
        String lookupKey = dataSourceProperties.getDefaultName();

        // TENANT 模式下只加载默认池，不压入路由栈。
        // 租户 key 只能由 DynamicDatasourceInterceptor 在鉴权通过后压入。
        if (resolveMode() == TenantRoutingMode.TENANT) {
            super.loadDataSource(lookupKey, dataSourceProperties);
            return;
        }

        // OFF / METADATA 模式保留原行为
        super.loadDataSource(lookupKey, dataSourceProperties);
        DynamicContextHolder.push(lookupKey);
    }

    @Override
    public void removeDataSource() {
        DynamicContextHolder.clear();
    }

    @Override
    public <T> T get(Supplier<T> supplier) {
        try {
            this.switchDataSource();
            return supplier.get();
        } finally {
            this.removeDataSource();
        }
    }

    private TenantRoutingMode resolveMode() {
        if (tenantRoutingProperties.getMode() != null) {
            return tenantRoutingProperties.getMode();
        }
        boolean enabled = resolverProvider.orderedStream().findFirst()
                .map(TenantDataSourceResolver::enabled)
                .orElse(false);
        return enabled ? TenantRoutingMode.TENANT : TenantRoutingMode.OFF;
    }
}

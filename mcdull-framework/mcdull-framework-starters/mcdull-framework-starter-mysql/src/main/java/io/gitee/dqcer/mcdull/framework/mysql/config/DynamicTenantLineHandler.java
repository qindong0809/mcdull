package io.gitee.dqcer.mcdull.framework.mysql.config;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import io.gitee.dqcer.mcdull.framework.base.storage.TenantContext;
import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTableRegistry;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.StringValue;

import java.util.List;
import java.util.Locale;

/**
 * 动态租户行级拦截器处理器。
 *
 * <p>租户值统一从 {@link TenantContext} 取（切库与行级注入的唯一事实源），
 * 以 {@link StringValue} 对齐 {@code tenant_id varchar(40)}；上下文缺失时 fail-closed。
 * 受管表范围由所有 {@link TenantTableRegistry} 实现按 OR 组合决定，两种隔离模式统一注入，
 * 与 Schema 模式形成纵深防御而非互斥分支。
 *
 * @author dqcer
 */
public class DynamicTenantLineHandler implements TenantLineHandler {

    private final List<TenantTableRegistry> registries;

    public DynamicTenantLineHandler(List<TenantTableRegistry> registries) {
        this.registries = List.copyOf(registries);
    }

    @Override
    public Expression getTenantId() {
        return new StringValue(TenantContext.currentTenantId());
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        if (tableName == null) {
            return true;
        }
        String normalized = tableName.toLowerCase(Locale.ROOT);
        return registries.stream().noneMatch(registry -> registry.isTenantTable(normalized));
    }
}

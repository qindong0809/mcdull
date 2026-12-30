package io.gitee.dqcer.mcdull.framework.mysql.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTableRegistry;

import java.util.Locale;
import java.util.Set;

/**
 * 默认租户表注册表：覆盖既有工作流行级隔离表，保持现网行为不回退。
 *
 * <p>业务模块（如 ticket）通过贡献额外的 {@link TenantTableRegistry} Bean 声明自身受管表，
 * 与默认实现按 OR 组合；本类不感知任何业务表前缀。
 *
 * @author dqcer
 */
public class DefaultTenantTableRegistry implements TenantTableRegistry {

    private static final Set<String> TENANT_TABLES = Set.of(
            "flow_definition", "flow_node", "flow_skip", "flow_instance",
            "flow_task", "flow_his_task", "flow_user", "flow_event_outbox");

    @Override
    public boolean isTenantTable(String tableName) {
        return tableName != null && TENANT_TABLES.contains(tableName.toLowerCase(Locale.ROOT));
    }
}

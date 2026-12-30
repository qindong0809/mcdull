package io.gitee.dqcer.mcdull.workflow.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTableRegistry;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 工作流模块租户表注册表：补齐框架默认 8 张 flow_* 之外的工作流业务表。
 *
 * <p>默认注册表 {@code DefaultTenantTableRegistry} 覆盖 flow_* 系列，本实现与之按 OR 组合，
 * 声明 {@code workflow_idempotency} 也受公共层统一注入 tenant_id，
 * 避免幂等组件无上下文时回退 "0" 造成跨租户键碰撞。
 *
 * @author dqcer
 */
@Component
public class WorkflowTenantTableRegistry implements TenantTableRegistry {

    @Override
    public boolean isTenantTable(String tableName) {
        return tableName != null
                && "workflow_idempotency".equals(tableName.toLowerCase(Locale.ROOT));
    }
}

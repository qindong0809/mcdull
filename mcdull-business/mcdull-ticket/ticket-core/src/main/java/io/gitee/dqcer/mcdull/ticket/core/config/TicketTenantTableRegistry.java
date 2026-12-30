package io.gitee.dqcer.mcdull.ticket.core.config;

import io.gitee.dqcer.mcdull.framework.spi.datasource.TenantTableRegistry;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * 工单模块租户表注册表：声明 tk_* 表由公共层统一注入 tenant_id。
 *
 * <p>通过 SPI 贡献表边界，框架层无需硬编码业务表；回调等无会话入口以
 * {@code @InterceptorIgnore(tenantLine = "true")} 反查归属后再绑定上下文。
 *
 * @author dqcer
 */
@Component
public class TicketTenantTableRegistry implements TenantTableRegistry {

    @Override
    public boolean isTenantTable(String tableName) {
        return tableName != null && tableName.toLowerCase(Locale.ROOT).startsWith("tk_");
    }
}

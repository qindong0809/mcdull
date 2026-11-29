package io.gitee.dqcer.mcdull.framework.mysql.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 租户路由配置。
 *
 * @author dqcer
 */
@ConfigurationProperties(prefix = "mcdull.tenant")
public class TenantRoutingProperties {

    /**
     * 未配置时根据是否存在启用的 TenantDataSourceResolver 推断：
     * 有 resolver -> TENANT，无 resolver -> OFF。
     */
    private TenantRoutingMode mode;

    /**
     * TENANT 模式下是否禁止把默认数据源当作路由兜底。
     */
    private boolean masterGuard = true;

    public TenantRoutingMode getMode() {
        return mode;
    }

    public void setMode(TenantRoutingMode mode) {
        this.mode = mode;
    }

    public boolean isMasterGuard() {
        return masterGuard;
    }

    public void setMasterGuard(boolean masterGuard) {
        this.masterGuard = masterGuard;
    }
}

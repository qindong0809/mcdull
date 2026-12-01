package io.gitee.dqcer.mcdull.system.api.vo;

import lombok.Data;

/**
 * 租户路由决策传输对象。
 *
 * @author dqcer
 */
@Data
public class TenantRoutingDecisionVO {

    private Boolean authorized;

    private RemoteTenantDataSourceInfoVO dataSource;
}

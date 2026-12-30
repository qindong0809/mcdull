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

    /** 隔离模式 code：1=独立库(DATABASE)，2=共享库-行隔离(ROW)；null 兼容旧缓存，消费方兜底为 1 */
    private Integer isolationMode;
}

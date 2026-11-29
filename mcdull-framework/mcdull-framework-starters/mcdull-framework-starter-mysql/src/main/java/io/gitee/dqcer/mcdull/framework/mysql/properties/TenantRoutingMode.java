package io.gitee.dqcer.mcdull.framework.mysql.properties;

/**
 * 租户路由模式。
 *
 * @author dqcer
 */
public enum TenantRoutingMode {

    /** 非租户应用，不执行租户切库 */
    OFF,

    /** 元数据服务，例如 system，合法使用 master，不切租户库 */
    METADATA,

    /** 业务服务，必须按 tid 切租户库，禁止 master 兜底 */
    TENANT
}

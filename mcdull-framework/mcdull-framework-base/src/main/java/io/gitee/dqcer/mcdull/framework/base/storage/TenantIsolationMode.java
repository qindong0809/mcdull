package io.gitee.dqcer.mcdull.framework.base.storage;

import io.gitee.dqcer.mcdull.framework.base.exception.TenantRoutingException;
import io.gitee.dqcer.mcdull.framework.base.wrapper.TenantCode;

/**
 * 租户数据隔离模式。
 *
 * <p>属于公共层基础设施语义，不依赖任何业务枚举；code 与
 * {@code platform_tenant.isolation_mode tinyint} 及 {@code TenantRoutingDecision} 中的常量对齐。
 *
 * @author dqcer
 */
public enum TenantIsolationMode {

    /** 独立库：租户数据落在各自 tenant_{id} 物理库 */
    DATABASE(1, "独立库"),

    /** 共享库行隔离：多租户共享表，由公共层自动注入 tenant_id 过滤与归属 */
    ROW(2, "共享库-行隔离");

    private final int code;
    private final String desc;

    TenantIsolationMode(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 按 DB 模式 code 解析，未知 code 一律 fail-closed。
     */
    public static TenantIsolationMode ofCode(Integer code) {
        if (code != null) {
            for (TenantIsolationMode mode : values()) {
                if (mode.code == code) {
                    return mode;
                }
            }
        }
        throw new TenantRoutingException(TenantCode.ROUTING_VIOLATION);
    }
}

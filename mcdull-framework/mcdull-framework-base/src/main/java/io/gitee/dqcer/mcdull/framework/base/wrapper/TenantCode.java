package io.gitee.dqcer.mcdull.framework.base.wrapper;

/**
 * 租户路由相关返回码。
 *
 * @author dqcer
 */
public enum TenantCode implements ICode {

    TENANT_FORBIDDEN(403, "system.tenant.forbidden"),
    DATASOURCE_FORBIDDEN(403, "system.datasource.forbidden"),
    DS_UNAVAILABLE(503, "system.tenant.datasource.unavailable"),
    DS_INVALID(500, "system.tenant.datasource.invalid"),
    DS_DECRYPT_FAILED(500, "system.tenant.datasource.decrypt.failed"),
    ROUTING_VIOLATION(500, "system.tenant.routing.violation"),
    DS_LIMIT(503, "system.datasource.limit");

    private final Integer code;
    private final String message;

    TenantCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

    @Override
    public Integer getCode() {
        return code;
    }

    @Override
    public String getMessage() {
        return message;
    }
}

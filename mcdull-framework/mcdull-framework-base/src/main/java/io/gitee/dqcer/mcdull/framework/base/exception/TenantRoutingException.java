package io.gitee.dqcer.mcdull.framework.base.exception;

import io.gitee.dqcer.mcdull.framework.base.wrapper.ICode;

/**
 * 租户数据源路由失败异常。
 * <p>
 * 这类失败必须 fail-closed，不能降级为 master 数据源。
 *
 * @author dqcer
 */
public class TenantRoutingException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public TenantRoutingException(ICode code) {
        super(code);
    }

    public TenantRoutingException(ICode code, Throwable cause) {
        super(code);
        if (cause != null) {
            this.initCause(cause);
        }
    }
}

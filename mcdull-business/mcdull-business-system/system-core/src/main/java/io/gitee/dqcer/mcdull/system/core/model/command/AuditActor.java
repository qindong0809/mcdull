package io.gitee.dqcer.mcdull.system.core.model.command;

import lombok.EqualsAndHashCode;
import lombok.Getter;

/**
 * 审计操作人。
 *
 * <p>由业务用例在边界显式构造，避免审计服务从会话中隐式猜测操作人。
 * userId 是稳定身份，loginName 是发生操作时的展示快照。</p>
 *
 * @author dqcer
 * @since 2026-12-15
 */
@Getter
@EqualsAndHashCode
public final class AuditActor {

    /** 系统内部触发时使用的用户 ID */
    public static final Integer SYSTEM_USER_ID = 0;

    /** 系统内部触发时使用的登录名 */
    public static final String SYSTEM_LOGIN_NAME = "system";

    private final Integer userId;
    private final String loginName;

    private AuditActor(Integer userId, String loginName) {
        this.userId = userId;
        this.loginName = loginName;
    }

    public static AuditActor of(Integer userId, String loginName) {
        if (userId == null) {
            throw new IllegalArgumentException("audit actor userId must not be null");
        }
        if (loginName == null || loginName.isBlank()) {
            throw new IllegalArgumentException("audit actor loginName must not be blank");
        }
        return new AuditActor(userId, loginName);
    }

    public static AuditActor system() {
        return new AuditActor(SYSTEM_USER_ID, SYSTEM_LOGIN_NAME);
    }
}

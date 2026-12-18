package io.gitee.dqcer.mcdull.system.core.web.support;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import io.gitee.dqcer.mcdull.framework.base.storage.IUserSession;
import io.gitee.dqcer.mcdull.framework.base.storage.UserContextHolder;
import io.gitee.dqcer.mcdull.system.core.model.command.AuditActor;

/**
 * 审计操作人解析器。
 *
 * <p>把框架会话上下文适配为审计命令对象，属于应用层与框架的边界。
 * 业务用例在边界显式解析操作人，审计服务不再从会话隐式猜测。</p>
 *
 * <p>无状态静态工具，与 {@link UserContextHolder} 风格一致，避免业务 service 额外注入。</p>
 */
public final class AuditActorProvider {

    private AuditActorProvider() {
    }

    public static AuditActor current() {
        IUserSession session = UserContextHolder.current();
        if (session == null || StrUtil.isBlank(session.getLoginName())) {
            return AuditActor.system();
        }
        Integer userId = Convert.toInt(session.getUserId(), AuditActor.SYSTEM_USER_ID);
        return AuditActor.of(userId, session.getLoginName());
    }
}

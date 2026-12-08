package io.gitee.dqcer.mcdull.framework.security;

import cn.dev33.satoken.stp.StpLogic;
import cn.dev33.satoken.stp.StpUtil;

/**
 * StpLogic 门面类，管理项目中所有的 StpLogic 账号体系
 *
 * @author dqcer
 * @since 2025/08/28
 */
public class StpKit {

    /**
     * PCUser 业务端。默认原生会话对象
     */
    public static final StpLogic DEFAULT = StpUtil.stpLogic;

    /**
     * PCAdmin 业务管理端。
     * <p>
     * {@code "admin"} 是 Sa-Token 的端点命名空间（隔离多端会话的标识），
     * 与业务角色编码 {@code SUPER_ADMIN_ROLE} 无语义关联，值相同只是历史巧合。
     */
    public static final StpLogic ADMIN = new StpLogic("admin");

    /**
     * AppUser 移动业务端
     */
    public static final StpLogic APP_USER = new StpLogic("app_user");
}

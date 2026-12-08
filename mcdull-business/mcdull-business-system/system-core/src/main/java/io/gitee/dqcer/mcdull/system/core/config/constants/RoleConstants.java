package io.gitee.dqcer.mcdull.system.core.config.constants;

/**
 * 角色相关常量。
 *
 * <p>超级管理员角色编码是 system 域内的业务取值（用于权限判定），
 * 不是跨服务契约，因此不放在 system-api，也不属于 framework。
 *
 * @author dqcer
 * @since 2026-12-08
 */
public final class RoleConstants {

    /**
     * 超级管理员角色编码：该角色绕过常规菜单权限过滤，直接获得全部模块权限。
     */
    public static final String SUPER_ADMIN_ROLE = "admin";

    private RoleConstants() {
    }
}

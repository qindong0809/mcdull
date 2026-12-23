package io.gitee.dqcer.mcdull.system.core.model.enums;

import io.gitee.dqcer.mcdull.common.enums.ApplicationCode;
import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;
import lombok.Getter;

import java.util.Collection;

/**
 * 应用分类枚举：应用身份、权限语义与门户展示元数据统一维护。
 *
 * @author dqcer
 * @since 2026/11/23
 */
@Getter
public enum ApplicationEnum implements IEnum<String> {

    ADMINISTRATOR("platform", "后台管理", "platform:", "/platform/",
            "platform", "tool", "settings", true, true, null),

    SYSTEM("system", "系统设置", "system:", "/system/",
            "platform", "tool", "settings", true, true, null),

    WORKFLOW("workflow", "工作流", "workflow:", "/workflow/",
            "tenant", "business", "workflow", true, true, null),

    TICKET("ticket", "工单服务", "ticket:", "/ticket/",
            "tenant", "business", "ticket", true, true, null),

    ASSISTANT("assistant", "AI 助手", "assistant:", "/assistant/",
            "tenant", "ai", "ai", false, true, null),

    AI("ai", "智能助手", "ai:", "/ai/",
            "tenant", "ai", "ai", false, true, null),

    AGENT_GOV("gov", "Agent 治理", "agent:", "/agent/",
            "platform", "tool", "gov", false, true, null),

    FORM("form", "表单设计器", null, null,
            "tenant", "business", "workflow", false, false, WORKFLOW),

    MONITOR("monitor", "流程监控", null, null,
            "tenant", "business", "workflow", false, false, WORKFLOW),

    DICT("dict", "数据字典", null, null,
            "platform", "tool", "settings", false, false, SYSTEM);

    /**
     * 权限码前缀，用户拥有该前缀下的任意权限即可看到此应用；快捷入口沿用归属应用
     */
    private final String permissionPrefix;

    /**
     * 菜单路径片段，用于兜底识别无权限码的页面；快捷入口沿用归属应用
     */
    private final String pathPrefix;

    /**
     * 平台应用 / 租户应用
     */
    private final String scope;

    /**
     * 门户分组
     */
    private final String group;

    /**
     * 门户入口标识
     */
    private final String target;

    /**
     * 是否默认常用
     */
    private final boolean favorite;

    /**
     * 是否为独立应用；快捷入口为 false
     */
    private final boolean application;

    /**
     * 快捷入口归属应用；独立应用为 null
     */
    private final ApplicationEnum owner;

    ApplicationEnum(String code, String portalName, String permissionPrefix, String pathPrefix,
                    String scope, String group, String target, boolean favorite, boolean application,
                    ApplicationEnum owner) {
        init(code, portalName);
        this.permissionPrefix = permissionPrefix;
        this.pathPrefix = pathPrefix;
        this.scope = scope;
        this.group = group;
        this.target = target;
        this.favorite = favorite;
        this.application = application;
        this.owner = owner;
    }

    /**
     * 展示名称，统一使用门户名称
     */
    public String getPortalName() {
        return getText();
    }

    /**
     * 快捷入口沿用归属应用的权限前缀
     */
    public String getPermissionPrefix() {
        return owner == null ? permissionPrefix : owner.getPermissionPrefix();
    }

    /**
     * 快捷入口沿用归属应用的路径前缀
     */
    public String getPathPrefix() {
        return owner == null ? pathPrefix : owner.getPathPrefix();
    }

    /**
     * 前端切换应用上下文时使用的编码；快捷入口切到归属应用
     */
    public String getAppCode() {
        return owner == null ? getCode() : owner.getCode();
    }

    /**
     * 是否为独立应用：可出现在可见应用列表，也可作为租户授权项
     */
    public boolean isApplication() {
        return application;
    }

    /**
     * 对应的跨业务应用身份编码；门户元数据仍由本枚举承载。
     * 公共枚举未收录的应用（如 form/monitor）依赖此桥接保持一致。
     */
    public ApplicationCode identity() {
        for (ApplicationCode code : ApplicationCode.values()) {
            if (code.getCode().equals(getCode())) {
                return code;
            }
        }
        return null;
    }

    /**
     * 与 ApplicationServiceImpl 共用的可见性判定
     */
    public boolean visibleTo(boolean administrator, Collection<String> permissions) {
        return administrator || (permissions != null
                && permissions.stream().anyMatch(permission -> permission.startsWith(getPermissionPrefix())));
    }
}

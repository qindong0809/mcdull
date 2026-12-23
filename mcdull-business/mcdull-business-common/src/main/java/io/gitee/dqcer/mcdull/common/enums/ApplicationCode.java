package io.gitee.dqcer.mcdull.common.enums;

import io.gitee.dqcer.mcdull.framework.web.enums.IEnum;

/**
 * 应用身份编码：跨业务共享的最小应用标识。
 *
 * <p>只含 code 与 name，不承载权限前缀、菜单路径等门户元数据（留在 system 的 ApplicationEnum）。
 * 用途：租户授权项、flowCode 前缀校验、回调路由键解析。</p>
 *
 * @author dqcer
 */
public enum ApplicationCode implements IEnum<String> {

    SYSTEM("system", "系统设置"),

    ADMINISTRATOR("platform", "后台管理"),

    WORKFLOW("workflow", "工作流"),

    TICKET("ticket", "工单服务"),

    ASSISTANT("assistant", "AI 助手"),

    AI("ai", "智能助手"),

    GOV("gov", "Agent 治理"),

    FORM("form", "表单设计器"),

    MONITOR("monitor", "流程监控"),

    DICT("dict", "数据字典");

    ApplicationCode(String code, String text) {
        this.init(code, text);
    }

    /**
     * 判断编码是否为已知应用。
     */
    public static boolean contains(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        for (ApplicationCode value : values()) {
            if (value.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 解析 flowCode 的前缀应用编码：取第一个下划线之前的部分。
     *
     * <p>约定 flowCode = {applicationCode}_{flowName}，无下划线视为无前缀。</p>
     */
    public static String prefixOf(String flowCode) {
        if (flowCode == null || flowCode.isBlank()) {
            return null;
        }
        int index = flowCode.indexOf('_');
        return index <= 0 ? null : flowCode.substring(0, index).toLowerCase();
    }
}

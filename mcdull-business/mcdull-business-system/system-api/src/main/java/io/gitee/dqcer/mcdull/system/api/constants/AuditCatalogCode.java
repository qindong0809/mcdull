package io.gitee.dqcer.mcdull.system.api.constants;

/**
 * 审计目录码。
 *
 * <p>取值与菜单 code / 权限码保持一致，用于把审计记录归到确定菜单目录下。
 * 这里是调用方与服务方必须一致的契约常量，随 system-api 版本演进，不做配置项。</p>
 *
 * @author dqcer
 * @since 2026-12-15
 */
public final class AuditCatalogCode {

    /** 系统内部触发或无法归类时的兜底目录 */
    public static final String SYSTEM = "system";

    /** 用户管理目录 */
    public static final String SYSTEM_USER = "system:user:write";

    private AuditCatalogCode() {
    }
}

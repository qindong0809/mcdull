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

    /** 角色管理目录 */
    public static final String SYSTEM_ROLE = "system:role:write";

    /** 菜单管理目录 */
    public static final String SYSTEM_MENU = "system:menu:write";

    /** 部门管理目录 */
    public static final String SYSTEM_DEPARTMENT = "system:department:write";

    /** 密码策略目录 */
    public static final String SYSTEM_PASSWORD_POLICY = "system:support:password_policy:write";

    /** 表单管理目录 */
    public static final String SYSTEM_FORM = "system:support:form:write";

    /** 字典管理目录 */
    public static final String SYSTEM_DICT = "system:support:dict:write";

    /** 帮助文档目录 */
    public static final String SYSTEM_HELP_DOC = "system:support:helpDoc:write";

    /** 帮助文档分类目录 */
    public static final String SYSTEM_HELP_DOC_CATALOG = "system:support:helpDocCatalog:write";

    /** 参数配置目录 */
    public static final String SYSTEM_CONFIG = "system:support:config:write";

    /** 变更日志目录 */
    public static final String SYSTEM_CHANGE_LOG = "system:support:changeLog:write";

    /** 国际化目录（语言与消息共用） */
    public static final String PLATFORM_I18N = "platform:i18n:write";

    private AuditCatalogCode() {
    }
}

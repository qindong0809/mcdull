package io.gitee.dqcer.mcdull.framework.base.storage;

/**
 * 可写会话契约。
 *
 * <p>只有登录流程（HttpTraceLogFilter、AuthSessionFilter、Authority、各端 LoginController）、
 * 审计切面与异步传播器拿得到本类型。继承 {@link IUserSession}，写入方同时具备读能力；
 * 反过来不成立——普通调用方只拿到只读契约，无法修改会话。
 *
 * <p>本接口同样受白名单规则守护，禁止加入业务字段。
 *
 * @author dqcer
 * @since 2026-12-08
 */
public interface IMutableUserSession extends IUserSession {

    void setUserId(String userId);

    void setLoginName(String loginName);

    void setTenantId(Integer tenantId);

    void setTenantIds(java.util.Set<Integer> tenantIds);

    void setAdministratorFlag(Boolean administratorFlag);

    void setRoleId(Integer roleId);

    void setLanguage(String language);

    void setZoneIdStr(String zoneIdStr);

    void setDateFormat(String dateFormat);

    void setAppendTimezoneStyle(Boolean appendTimezoneStyle);

    void setTraceId(String traceId);

    void setNow(java.util.Date now);

    void setRequestUrl(String requestUrl);

    void setPermissionCode(String permissionCode);

    /** 以下技术上下文仅可写实现持有，只读契约不暴露 */
    String getTraceId();

    java.util.Date getNow();

    String getRequestUrl();

    String getPermissionCode();

    /** 从只读快照复制全部身份/展示/角色字段（不含链路技术上下文） */
    default void copyCommon(IUserSession source) {
        this.setUserId(source.getUserId());
        this.setAdministratorFlag(source.getAdministratorFlag());
        this.setTenantId(source.getTenantId());
        this.setTenantIds(source.getTenantIds());
        this.setRoleId(source.getRoleId());
        this.setLoginName(source.getLoginName());
        this.setZoneIdStr(source.getZoneIdStr());
        this.setDateFormat(source.getDateFormat());
        this.setAppendTimezoneStyle(source.getAppendTimezoneStyle());
        this.setLanguage(source.getLanguage());
    }
}

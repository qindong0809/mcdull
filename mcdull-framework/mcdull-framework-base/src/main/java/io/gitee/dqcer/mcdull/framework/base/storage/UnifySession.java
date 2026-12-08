package io.gitee.dqcer.mcdull.framework.base.storage;

import java.io.Serializable;
import java.util.Date;
import java.util.Set;

/**
 * 统一会话（可写实现）。
 *
 * <p>framework 承载的默认会话实现：身份/展示/链路上下文的完整载体。
 * 对业务侧只暴露 {@link IUserSession} 只读视图；写入方通过 {@link IMutableUserSession}。
 *
 * @author dqcer
 * @since 2021/11/13
 */
public class UnifySession implements IMutableUserSession, Serializable {

    private static final long serialVersionUID = 1L;

    private String userId;
    private String loginName;
    private Integer tenantId;
    private Set<Integer> tenantIds;
    private Boolean administratorFlag;
    private Integer roleId;
    private String language;
    private String zoneIdStr;
    private String dateFormat;
    private Boolean appendTimezoneStyle;
    private String traceId;
    private Date now;
    private String requestUrl;
    private String permissionCode;

    @Override
    public String getUserId() {
        return userId;
    }

    @Override
    public void setUserId(String userId) {
        this.userId = userId;
    }

    @Override
    public String getLoginName() {
        return loginName;
    }

    @Override
    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    @Override
    public Integer getTenantId() {
        return tenantId;
    }

    @Override
    public void setTenantId(Integer tenantId) {
        this.tenantId = tenantId;
    }

    @Override
    public Set<Integer> getTenantIds() {
        return tenantIds;
    }

    @Override
    public void setTenantIds(Set<Integer> tenantIds) {
        this.tenantIds = tenantIds;
    }

    @Override
    public Boolean getAdministratorFlag() {
        return administratorFlag;
    }

    @Override
    public void setAdministratorFlag(Boolean administratorFlag) {
        this.administratorFlag = administratorFlag;
    }

    @Override
    public Integer getRoleId() {
        return roleId;
    }

    @Override
    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    @Override
    public String getLanguage() {
        return language;
    }

    @Override
    public void setLanguage(String language) {
        this.language = language;
    }

    @Override
    public String getZoneIdStr() {
        return zoneIdStr;
    }

    @Override
    public void setZoneIdStr(String zoneIdStr) {
        this.zoneIdStr = zoneIdStr;
    }

    @Override
    public String getDateFormat() {
        return dateFormat;
    }

    @Override
    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    @Override
    public Boolean getAppendTimezoneStyle() {
        return appendTimezoneStyle;
    }

    @Override
    public void setAppendTimezoneStyle(Boolean appendTimezoneStyle) {
        this.appendTimezoneStyle = appendTimezoneStyle;
    }

    @Override
    public String getTraceId() {
        return traceId;
    }

    @Override
    public void setTraceId(String traceId) {
        this.traceId = traceId;
    }

    @Override
    public Date getNow() {
        return now;
    }

    @Override
    public void setNow(Date now) {
        this.now = now;
    }

    @Override
    public String getRequestUrl() {
        return requestUrl;
    }

    @Override
    public void setRequestUrl(String requestUrl) {
        this.requestUrl = requestUrl;
    }

    @Override
    public String getPermissionCode() {
        return permissionCode;
    }

    @Override
    public void setPermissionCode(String permissionCode) {
        this.permissionCode = permissionCode;
    }
}

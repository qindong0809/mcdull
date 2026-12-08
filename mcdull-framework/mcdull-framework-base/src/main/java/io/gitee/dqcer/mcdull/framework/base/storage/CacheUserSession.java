package io.gitee.dqcer.mcdull.framework.base.storage;

import java.io.Serializable;

/**
 * 缓存的用户
 *
 * @author dqcer
 * @since 2021/11/14
 */
public class CacheUserSession implements IUserSession, Serializable {

    private static final long serialVersionUID = 1L;

    private String userId;

    private String loginName;

    private Integer tenantId;

    /** 用户被授权的租户 ID 集合，登录时写入 */
    private java.util.Set<Integer> tenantIds;

    private Boolean administratorFlag;

    /** 当前生效角色 ID，登录时按确定性规则选取并写入 */
    private Integer roleId;

    private String language;

    private String zoneIdStr;

    private String dateFormat;

    private Boolean appendTimezoneStyle;

    @Override
    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    @Override
    public Boolean getAppendTimezoneStyle() {
        return appendTimezoneStyle;
    }

    public void setAppendTimezoneStyle(Boolean appendTimezoneStyle) {
        this.appendTimezoneStyle = appendTimezoneStyle;
    }

    @Override
    public String getLoginName() {
        return loginName;
    }

    public void setLoginName(String loginName) {
        this.loginName = loginName;
    }

    @Override
    public Integer getRoleId() {
        return roleId;
    }

    public void setRoleId(Integer roleId) {
        this.roleId = roleId;
    }

    @Override
    public Integer getTenantId() {
        return tenantId;
    }

    public void setTenantId(Integer tenantId) {
        this.tenantId = tenantId;
    }

    @Override
    public java.util.Set<Integer> getTenantIds() {
        return tenantIds;
    }

    public void setTenantIds(java.util.Set<Integer> tenantIds) {
        this.tenantIds = tenantIds;
    }

    @Override
    public Boolean getAdministratorFlag() {
        return administratorFlag;
    }

    public void setAdministratorFlag(Boolean administratorFlag) {
        this.administratorFlag = administratorFlag;
    }

    @Override
    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    @Override
    public String getZoneIdStr() {
        return zoneIdStr;
    }

    public void setZoneIdStr(String zoneIdStr) {
        this.zoneIdStr = zoneIdStr;
    }

    @Override
    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }
}

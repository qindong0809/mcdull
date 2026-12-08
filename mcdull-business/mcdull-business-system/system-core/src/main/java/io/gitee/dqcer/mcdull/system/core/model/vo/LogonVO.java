package io.gitee.dqcer.mcdull.system.core.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.gitee.dqcer.mcdull.framework.json.deserialize.DynamicDateDeserialize;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateFormat;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateSerialize;
import io.gitee.dqcer.mcdull.system.api.model.vo.RoleVO;
import io.gitee.dqcer.mcdull.system.core.model.bo.UserSessionBO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 登录视图对象
 *
 * @author dqcer
 * @since 2024/03/09
 */
@Getter
@Setter
@ToString
public class LogonVO extends UserSessionBO implements VO {

    @Schema(description = "token")
    private String token;

    @Schema(description = "当前应用编码")
    private String currentAppCode;

    @Schema(description = "当前用户可切换的角色列表")
    private List<RoleVO> roleList;

    @Schema(description = "当前生效角色 id")
    private Integer currentRoleId;

    @Schema(description = "菜单列表")
    private List<MenuVO> menuList;

    @Schema(description = "权限码列表")
    private List<String> permissionList;

    @Schema(description = "可访问租户列表")
    private List<TenantVO> tenantList;

    @Schema(description = "上次登录ip")
    private String lastLoginIp;

    @Schema(description = "上次登录ip地区")
    private String lastLoginIpRegion;

    @Schema(description = "上次登录user-agent")
    private String lastLoginUserAgent;

    @Schema(description = "上次登录时间")
    @DynamicDateFormat(dateFormat = DatePattern.NORM_DATETIME_PATTERN)
    @JsonSerialize(using = DynamicDateSerialize.class)
    @JsonDeserialize(using = DynamicDateDeserialize.class)
    private Date lastLoginTime;
}

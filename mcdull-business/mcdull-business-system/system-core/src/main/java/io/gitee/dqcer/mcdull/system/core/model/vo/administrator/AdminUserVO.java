package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateFormat;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateSerialize;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class AdminUserVO implements VO {

    private Integer id;

    /** 登录账号 */
    private String username;

    /** 用户名称 */
    private String nickname;

    private String email;

    private String description;

    /** 1 正常，2 停用 */
    private Integer status;

    /** 是否超级管理员 */
    private Boolean administratorFlag;

    @DynamicDateFormat(enableTimezone = true, showTime = true)
    @JsonSerialize(using = DynamicDateSerialize.class)
    private Date createTime;

    @DynamicDateFormat(enableTimezone = true, showTime = true)
    @JsonSerialize(using = DynamicDateSerialize.class)
    private Date updateTime;

    private String createUserString;

    private String updateUserString;

    /** 已分配角色 */
    private List<Integer> roleIds;
}

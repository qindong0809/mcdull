package io.gitee.dqcer.mcdull.system.core.model.vo.administrator;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import io.gitee.dqcer.mcdull.framework.base.support.VO;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateFormat;
import io.gitee.dqcer.mcdull.framework.json.serialize.DynamicDateSerialize;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class AdminRoleVO implements VO {

    private Integer id;

    private String name;

    private String code;

    private String description;

    private Integer sort;

    @DynamicDateFormat(enableTimezone = true, showTime = true)
    @JsonSerialize(using = DynamicDateSerialize.class)
    private Date createTime;

    @DynamicDateFormat(enableTimezone = true, showTime = true)
    @JsonSerialize(using = DynamicDateSerialize.class)
    private Date updateTime;

    /** 角色菜单 */
    private List<Integer> menuIds;
}

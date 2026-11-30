package io.gitee.dqcer.mcdull.system.facade.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 部门信息传输对象（服务间共享，不绑定展示格式）
 */
@Getter
@Setter
@ToString
public class DepartmentInfoDTO implements VO {

    private Integer departmentId;

    private String name;

    private Integer managerId;

    private String managerName;

    private Integer parentId;

    private Integer sort;

    private Date createTime;

    private Date updateTime;

}

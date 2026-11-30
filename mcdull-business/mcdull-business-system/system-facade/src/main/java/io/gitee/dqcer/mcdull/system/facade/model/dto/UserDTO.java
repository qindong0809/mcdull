package io.gitee.dqcer.mcdull.system.facade.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;
import lombok.ToString;

import java.util.Date;
import java.util.List;

/**
 * 用户传输对象（服务间共享，不绑定展示格式）
 */
@Data
@ToString
public class UserDTO implements VO {

    private static final long serialVersionUID = 1L;

    private Integer employeeId;

    private String loginName;

    private String actualName;

    private Integer gender;

    private String phone;

    private String email;

    private Integer departmentId;

    private String departmentName;

    private List<Integer> roleIdList;

    private List<String> roleNameList;

    private Boolean administratorFlag;

    private String remark;

    private Integer createdBy;

    private String createdByName;

    private Integer updatedBy;

    private String updatedByName;

    private Date createdTime;

    private Date updatedTime;

    private Boolean inactive;

}

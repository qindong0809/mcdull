package io.gitee.dqcer.mcdull.system.core.model.vo;

import lombok.Data;

import java.util.Date;

@Data
public class TenantUserVO {
    private Integer userId;
    private String loginName;
    private String actualName;
    private Integer departmentId;
    private String phone;
    private String email;
    private Boolean administratorFlag;
    private Boolean inactive;
    private Date joinedTime;
}

package io.gitee.dqcer.mcdull.system.facade.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 角色视图对象（共享给业务模块）
 */
@Data
public class RoleVO implements VO {

    private Integer roleId;

    private String roleName;

    private String roleCode;

    private String remark;

}

package io.gitee.dqcer.mcdull.system.core.model.entity.administrator;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.IdEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 管理端用户-角色关联实体。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("administrator_user_role")
public class AdminUserRoleEntity extends IdEntity<Integer> {

    private Integer userId;

    private Integer roleId;

    @TableField(fill = FieldFill.INSERT)
    private Date createdTime;
}

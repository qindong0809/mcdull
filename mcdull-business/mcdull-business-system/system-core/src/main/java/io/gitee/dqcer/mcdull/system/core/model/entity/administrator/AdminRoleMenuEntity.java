package io.gitee.dqcer.mcdull.system.core.model.entity.administrator;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.IdEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 管理端角色-菜单关联实体。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("administrator_role_menu")
public class AdminRoleMenuEntity extends IdEntity<Integer> {

    private Integer roleId;

    private Integer menuId;

    @TableField(fill = FieldFill.INSERT)
    private Date createdTime;
}

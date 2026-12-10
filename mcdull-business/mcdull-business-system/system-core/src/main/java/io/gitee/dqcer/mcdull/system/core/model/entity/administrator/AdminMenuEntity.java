package io.gitee.dqcer.mcdull.system.core.model.entity.administrator;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理端菜单实体（administrator_menu）。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("administrator_menu")
public class AdminMenuEntity extends BaseEntity<Integer> {

    private String menuName;

    private Integer menuType;

    private Integer parentId;

    private Integer sort;

    private Integer permsType;

    private String code;

    private Integer contextMenuId;

    private Boolean frameFlag;

    private String frameUrl;

    private Boolean cacheFlag;

    private Boolean visibleFlag;
}

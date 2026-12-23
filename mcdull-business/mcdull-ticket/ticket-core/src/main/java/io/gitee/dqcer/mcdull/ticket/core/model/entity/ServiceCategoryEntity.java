package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 服务目录分类（聚合根 ServiceCategory）。
 */
@Data
@TableName("tk_service_category")
public class ServiceCategoryEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String categoryCode;

    private String categoryName;

    private Integer parentId;

    private String icon;

    private Integer sort;






}

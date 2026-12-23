package io.gitee.dqcer.mcdull.ticket.core.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.gitee.dqcer.mcdull.framework.base.entity.BaseEntity;
import lombok.Data;


/**
 * 服务目录服务项（聚合根 ServiceCatalog，员工发单主入口）。
 */
@Data
@TableName("tk_service_catalog")
public class ServiceCatalogEntity extends BaseEntity<Integer> {


    private String tenantId;

    private String serviceCode;

    private String serviceName;

    private String serviceDescription;

    private String icon;

    private Integer categoryId;

    private Integer ticketTypeId;

    private Integer defaultFormVersionId;

    private Integer defaultGroupId;

    private Integer defaultSlaPolicyId;

    private Integer defaultPriority;

    private Integer approvalRequired;

    private Integer allowWithdraw;

    private String applicationInstruction;

    private String requiredMaterials;

    private String visibilityConfig;

    private Integer sort;






}

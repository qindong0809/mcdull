package io.gitee.dqcer.mcdull.ticket.core.model.vo;

import io.gitee.dqcer.mcdull.framework.base.support.VO;
import lombok.Data;

/**
 * 服务目录服务项 VO（员工门户展示）。
 */
@Data
public class ServiceCatalogVO implements VO {

    private Integer id;

    private String serviceCode;

    private String serviceName;

    private String serviceDescription;

    private String icon;

    private Integer categoryId;

    private Integer ticketTypeId;

    private Integer defaultFormVersionId;

    private Integer defaultPriority;

    private Boolean approvalRequired;

    private Boolean allowWithdraw;
}

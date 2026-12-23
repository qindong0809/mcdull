package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 服务目录服务项新增/编辑入参。
 */
@Data
public class ServiceCatalogDTO implements DTO {

    private Integer id;

    @NotBlank(message = "ticket.service.code.required")
    private String serviceCode;

    @NotBlank(message = "ticket.service.name.required")
    private String serviceName;

    private String serviceDescription;

    private String icon;

    @NotNull(message = "ticket.category.id.required")
    private Integer categoryId;

    @NotNull(message = "ticket.type.id.required")
    private Integer ticketTypeId;

    private Integer defaultFormVersionId;

    private Integer defaultGroupId;

    private Integer defaultSlaPolicyId;

    private Integer defaultPriority;

    private Boolean approvalRequired;

    private Boolean allowWithdraw;

    private String applicationInstruction;

    private String requiredMaterials;

    private String visibilityConfig;

    private Integer sort;
}

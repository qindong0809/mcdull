package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 工单类型新增/编辑入参。
 */
@Data
public class TicketTypeDTO implements DTO {

    private Integer id;

    @NotBlank(message = "ticket.type.code.required")
    private String code;

    @NotBlank(message = "ticket.type.name.required")
    private String name;

    private Boolean approvalRequired;

    private Integer defaultFormVersionId;

    private Integer defaultGroupId;

    private Integer defaultSlaPolicyId;

    private Integer sort;
}

package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 表单定义新增/编辑入参。
 */
@Data
public class TicketFormDefinitionDTO implements DTO {

    private Integer id;

    @NotBlank(message = "ticket.form.code.required")
    private String code;

    @NotBlank(message = "ticket.form.name.required")
    private String name;
}

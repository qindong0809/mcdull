package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 提交解决方案入参。
 */
@Data
public class TicketResolveDTO implements DTO {

    @NotBlank(message = "ticket.resolve.solution.required")
    private String solution;

    private Integer version;
}

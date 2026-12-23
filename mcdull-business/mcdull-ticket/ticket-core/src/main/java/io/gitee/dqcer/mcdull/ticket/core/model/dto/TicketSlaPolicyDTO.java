package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * SLA 策略新增/编辑入参（首期自然时间，工作日历字段预留）。
 */
@Data
public class TicketSlaPolicyDTO implements DTO {

    private Integer id;

    @NotBlank(message = "ticket.sla.code.required")
    private String code;

    @NotBlank(message = "ticket.sla.name.required")
    private String name;

    @NotNull(message = "ticket.sla.response.required")
    private Long responseMinutes;

    @NotNull(message = "ticket.sla.resolution.required")
    private Long resolutionMinutes;

    private Integer serviceId;

    private Integer ticketTypeId;

    private Integer priority;
}

package io.gitee.dqcer.mcdull.ticket.core.model.dto;

import io.gitee.dqcer.mcdull.framework.base.support.DTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建工单命令入参（申请人/租户/权限由可信上下文注入，不接收客户端传入）。
 */
@Data
public class TicketCreateDTO implements DTO {

    @NotNull(message = "ticket.service.id.required")
    private Integer serviceId;

    @NotBlank(message = "ticket.title.required")
    @Size(max = 255)
    private String title;

    @Size(max = 4000)
    private String description;

    private Integer priority;

    /** 表单实例扩展值（按字段编码+类型存储的 JSON） */
    private String typedDataJson;

    private String externalBizType;

    private String externalBizId;

    private String tags;
}
